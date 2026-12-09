-- Gradebook Manager schema. Run with:  mysql -u <user> -p < schema.sql
-- NOTE: this script DROPs and recreates every table, so re-running it wipes data.
-- (Reload sample data afterwards from dump.sql once that exists.)

CREATE DATABASE IF NOT EXISTS `cs410-project`;
USE `cs410-project`;

DROP VIEW IF EXISTS StudentClassGrade;
DROP VIEW IF EXISTS StudentCategoryWeighted;
DROP VIEW IF EXISTS StudentCategoryScore;
DROP TABLE IF EXISTS Grade;
DROP TABLE IF EXISTS Enrollments;
DROP TABLE IF EXISTS Student;
DROP TABLE IF EXISTS Assignment;
DROP TABLE IF EXISTS Categories;
DROP TABLE IF EXISTS Class;

-- D1: a class is identified by (course number, term, section)
CREATE TABLE Class (
    courseNum VARCHAR(10) NOT NULL,
    term VARCHAR(8) NOT NULL,
    sectionNum VARCHAR(8) NOT NULL,
    description VARCHAR(100),
    CONSTRAINT PK_Class PRIMARY KEY (courseNum, term, sectionNum)
);

-- D2: category names are unique within a class (enforced by the PK)
CREATE TABLE Categories (
    courseNum VARCHAR(10) NOT NULL,
    term VARCHAR(8) NOT NULL,
    sectionNum VARCHAR(8) NOT NULL,
    name VARCHAR(50) NOT NULL,
    weight DECIMAL(5, 2) NOT NULL,
    CONSTRAINT PK_Categories PRIMARY KEY (courseNum, term, sectionNum, name),
    CONSTRAINT CK_Categories_Weight CHECK (weight > 0),
    CONSTRAINT FK_Categories_Class FOREIGN KEY (courseNum, term, sectionNum)
        REFERENCES Class (courseNum, term, sectionNum)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- D3: an assignment belongs to exactly one category of its class.
-- UQ_Assignment_Name makes the assignment name unique per class (not per category).
CREATE TABLE Assignment (
    courseNum VARCHAR(10) NOT NULL,
    term VARCHAR(8) NOT NULL,
    sectionNum VARCHAR(8) NOT NULL,
    categoryName VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    pointVal DECIMAL(6, 2) NOT NULL,
    CONSTRAINT PK_Assignment PRIMARY KEY (courseNum, term, sectionNum, categoryName, name),
    CONSTRAINT UQ_Assignment_Name UNIQUE (courseNum, term, sectionNum, name),
    CONSTRAINT CK_Assignment_Points CHECK (pointVal > 0),
    CONSTRAINT FK_Assignment_Categories FOREIGN KEY (courseNum, term, sectionNum, categoryName)
        REFERENCES Categories (courseNum, term, sectionNum, name)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- D4: username and student ID are each unique across the whole system
CREATE TABLE Student (
    studentId INT NOT NULL,
    username VARCHAR(50) NOT NULL,
    lastName VARCHAR(50) NOT NULL,
    firstName VARCHAR(50) NOT NULL,
    CONSTRAINT PK_Student PRIMARY KEY (studentId),
    CONSTRAINT UQ_Student_Username UNIQUE (username)
);

-- D5: a student cannot be enrolled in the same class twice (enforced by the PK)
CREATE TABLE Enrollments (
    studentId INT NOT NULL,
    courseNum VARCHAR(10) NOT NULL,
    term VARCHAR(8) NOT NULL,
    sectionNum VARCHAR(8) NOT NULL,
    CONSTRAINT PK_Enrollments PRIMARY KEY (studentId, courseNum, term, sectionNum),
    CONSTRAINT FK_Enrollments_Student FOREIGN KEY (studentId)
        REFERENCES Student (studentId)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT FK_Enrollments_Class FOREIGN KEY (courseNum, term, sectionNum)
        REFERENCES Class (courseNum, term, sectionNum)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- D6: one grade per (student, assignment). "Ungraded" is the absence of a row,
-- never a 0 and never a NULL score, so score is NOT NULL.
-- D7: FK_Grade_Enrollment carries the class columns, so a grade can only exist
-- for a student who is enrolled in the class that owns the assignment.
CREATE TABLE Grade (
    studentId INT NOT NULL,
    courseNum VARCHAR(10) NOT NULL,
    term VARCHAR(8) NOT NULL,
    sectionNum VARCHAR(8) NOT NULL,
    categoryName VARCHAR(50) NOT NULL,
    assignmentName VARCHAR(100) NOT NULL,
    score DECIMAL(6, 2) NOT NULL,
    CONSTRAINT PK_Grade PRIMARY KEY (studentId, courseNum, term, sectionNum, categoryName, assignmentName),
    CONSTRAINT CK_Grade_Score CHECK (score >= 0),
    CONSTRAINT FK_Grade_Assignment FOREIGN KEY (courseNum, term, sectionNum, categoryName, assignmentName)
        REFERENCES Assignment (courseNum, term, sectionNum, categoryName, name)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT FK_Grade_Enrollment FOREIGN KEY (studentId, courseNum, term, sectionNum)
        REFERENCES Enrollments (studentId, courseNum, term, sectionNum)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- Index: serves `gradebook` / `show-students` (ORDER BY lastName) and name searches in show-students.
CREATE INDEX idx_student_name ON Student (lastName, firstName);
-- Index: serves `list-classes` (order by term, then course) and select-class lookups by term.
-- (The PK is course-first, so it cannot serve term-first access.)
CREATE INDEX idx_class_term_course ON Class (term, courseNum);


-- ---------------------------------------------------------------------------------------------
-- Reporting views (section 4 grade calculation). All arithmetic is done here, not in Java.
-- Arithmetic is done in DOUBLE so MySQL's DECIMAL division does not truncate intermediate
-- values (div_precision_increment); rounding only happens when the value is displayed.
-- ---------------------------------------------------------------------------------------------

-- One row per (enrolled student, category of that class) with the three point totals:
--   possible  = sum of point values of every assignment in the category
--   attempted = sum of point values of the assignments the student has a grade for
--   earned    = sum of the student's grades in the category
-- A category with no assignments gets possible = 0; an ungraded assignment is a missing Grade row.
CREATE VIEW StudentCategoryScore AS
SELECT e.studentId, c.courseNum, c.term, c.sectionNum,
       c.name AS categoryName,
       c.weight,
       COUNT(a.name) AS numAssignments,
       COUNT(g.score) AS numGraded,
       COALESCE(SUM(a.pointVal), 0) AS possible,
       COALESCE(SUM(CASE WHEN g.score IS NOT NULL THEN a.pointVal END), 0) AS attempted,
       COALESCE(SUM(g.score), 0) AS earned
FROM Enrollments e
JOIN Categories c
  ON c.courseNum = e.courseNum AND c.term = e.term AND c.sectionNum = e.sectionNum
LEFT JOIN Assignment a
  ON a.courseNum = c.courseNum AND a.term = c.term AND a.sectionNum = c.sectionNum
 AND a.categoryName = c.name
LEFT JOIN Grade g
  ON g.studentId = e.studentId
 AND g.courseNum = a.courseNum AND g.term = a.term AND g.sectionNum = a.sectionNum
 AND g.categoryName = a.categoryName AND g.assignmentName = a.name
GROUP BY e.studentId, c.courseNum, c.term, c.sectionNum, c.name, c.weight;

-- Adds each category's fraction and rescaled weight for both figures.
--   Total grade:     categories with possible > 0 take part; fraction = earned / possible.
--   Attempted grade: categories with attempted > 0 take part; fraction = earned / attempted.
-- The rescaled weight is weight * 100 / (sum of the weights of the categories taking part in that
-- figure), so excluded categories (no assignments / nothing attempted) drop out and the rest are
-- rescaled to sum to 100. Excluded categories get NULL fraction, weight and contribution.
CREATE VIEW StudentCategoryWeighted AS
SELECT scs.*,
       CASE WHEN possible > 0 THEN CAST(earned AS DOUBLE) / possible END AS totalFraction,
       CASE WHEN attempted > 0 THEN CAST(earned AS DOUBLE) / attempted END AS attemptedFraction,
       CASE WHEN possible > 0 THEN CAST(weight AS DOUBLE) * 100
            / SUM(CASE WHEN possible > 0 THEN weight END)
              OVER (PARTITION BY studentId, courseNum, term, sectionNum) END AS totalWeightPct,
       CASE WHEN attempted > 0 THEN CAST(weight AS DOUBLE) * 100
            / SUM(CASE WHEN attempted > 0 THEN weight END)
              OVER (PARTITION BY studentId, courseNum, term, sectionNum) END AS attemptedWeightPct
FROM StudentCategoryScore scs;

-- One row per (enrolled student, class): the two figures out of 100.
-- SUM ignores the NULL contributions of excluded categories. If no category was attempted, every
-- attempted contribution is NULL, so attemptedGrade is NULL (shown as n/a). A student with no
-- grades still has totalGrade 0 as long as the class has at least one assignment.
-- Students in a class with no categories at all have no row here (gradebook LEFT JOINs to it).
CREATE VIEW StudentClassGrade AS
SELECT studentId, courseNum, term, sectionNum,
       SUM(totalWeightPct * totalFraction) AS totalGrade,
       SUM(attemptedWeightPct * attemptedFraction) AS attemptedGrade
FROM StudentCategoryWeighted
GROUP BY studentId, courseNum, term, sectionNum;
