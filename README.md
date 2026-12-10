# CS410 Group Project
### Members:
- Jordan Clifton
- Aaron Eagleton

### Member Contributions:
#### Jordan Clifton
**Milestone 1:** Created the original ER diagram and CREATE TABLE statements (w/keys 
and constraints) that we used to build out our program. The sentences on how we intend 
to enforce D7.

**Milestone 2:** Implemented `new-class`, `add-category`, `add-assignment`, and 
`add-student`. Used AI to convert the project to a maven project. Created and turned 
in the Milestone 2 Status Note.

**Milestone 3:** Used AI to restructure the project such that not all classes are in 
one main file. Implemented `show-categories`, `show-assignments`, `show-students`, 
and `grade` commands. Demo video.

#### Aaron Eagleton
**Milestone 1:** Verified ER diagram and CREATE TABLE statements.

**Milestone 2:** Implemented `list-classes`, `select-class`, and `show-class`

**Milestone 3:** Implemented the `student-grades` and `gradebook` commands and the reporting views in schema.sql that compute the total and attempted grades (including the section 4 edge cases). Moved the `show-categories` and `show-assignments` calculations into SQL, removed string-built SQL from `show-students`, and made `add-student` a transaction. Created dump.sql with sample data, redrew the ER and relational diagrams for model.pdf, and completed the README (setup, reporting queries, indexes, D7).


## Setup Steps
MySQL version: developed on MySQL 8.0.46 and also tested on 8.4 LTS. Any 8.0.19+ server works
(the `grade` command uses the `INSERT ... AS new ON DUPLICATE KEY UPDATE` row-alias syntax).

Java 17 or later and Maven are required.

### How to load schema.sql and dump.sql
Both files are in `sql/`. Each one creates the `cs410-project` database if it is not there.

To load the sample data (classes, students and grades), run just the dump:
```
mysql -u <user> -p < sql/dump.sql
```
To start from an empty database instead, run the schema script:
```
mysql -u <user> -p < sql/schema.sql
```
Both scripts drop and recreate the tables, so running either one wipes what was there before.
On Windows PowerShell, `<` redirection is not supported; use
`Get-Content sql\dump.sql | mysql -u <user> -p` or run `source sql/dump.sql` from inside the `mysql` client.

The sample data has five classes across two terms (Sp26 and Fa26) and 14 students:
- `CS410 Fa26 1` is the main class: 4 categories, 9 assignments, 12 students. `participation` has no
  assignments, `project` has assignments but none graded yet, several students have ungraded homework,
  `hkim` has no grades at all, and `lchen` has an over-maximum grade on HW2.
- `CS410 Fa26 2` is set up exactly like the worked example in section 4 of the spec, so
  `select-class CS410 Fa26 2` then `student-grades alice` should print 45.45 total and 85.00 attempted.
- `CS410 Sp26 1`, `CS253 Sp26 1` and `CS321 Fa26 1` are smaller classes.

### How to configure credentials
Copy `config.properties.example` to `config.properties` in the directory you run the program from, and fill in
your values:
```
DB_URL=jdbc:mysql://127.0.0.1:3306/cs410-project?useSSL=false&allowPublicKeyRetrieval=true
DB_USER=your_mysql_user
DB_PASS=your_mysql_password
```
`config.properties` is in `.gitignore` and is not part of the submission. If the file is missing, or does not have
one of the keys, the program uses the environment variables `DB_URL`, `DB_USER` and `DB_PASS` instead.

### Compiling and Running
#### This is a Maven project and will require maven to compile

To compile the code package run
```
mvn package
```

Then to run the compiled package run (from the folder that has `config.properties`)
```
java -jar target/gradebook-1.0-SNAPSHOT.jar
```
Commands can also be piped in, e.g. `java -jar target/gradebook-1.0-SNAPSHOT.jar < commands.txt`.
`quit`, `exit` or end-of-input (Ctrl-D, or Ctrl-Z then Enter on Windows) closes the connection and exits with status 0.

## Code Structure
| File | Responsibility |
| --- | --- |
| `GradebookManager` | Entry point: loads settings, opens the connection, runs the read/execute loop |
| `CommandProcessor` | Tokenizes a line (quoted arguments allowed), checks arguments, dispatches; `help` text |
| `ClassService` | `new-class`, `list-classes`, `select-class`, `show-class` |
| `CategoryService` | `add-category`, `show-categories`, `add-assignment`, `show-assignments` |
| `StudentService` | `add-student` (both forms), `show-students` |
| `GradeService` | `grade` |
| `ReportService` | `student-grades`, `gradebook` |
| `ConsoleUtil` | Aligned table output and number parsing |
| `DbErrors` | Turns MySQL error codes into one-line `error:` messages |
| `Session` | The selected class and the quit flag |
| `EnvLoader` | Reads `config.properties` / environment variables |

Every value that comes from the user is passed to MySQL as a `PreparedStatement` parameter; no SQL is built by
string concatenation. All sums, weights, rescaling and averages are done in SQL; Java only loops over result
sets to format them (and checks that numbers typed by the user parse and are in range before sending them).

## Reporting Queries
Both reports are built on three views defined in `sql/schema.sql`. Each report is one SQL statement over those views.

### Views
```sql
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
```

### student-grades
```sql
WITH cat AS (
    SELECT scw.*
    FROM StudentCategoryWeighted scw
    JOIN Student s ON s.studentId = scw.studentId
    WHERE s.username = ? AND scw.courseNum = ? AND scw.term = ? AND scw.sectionNum = ?
)
SELECT cat.categoryName, cat.weight, cat.possible, cat.attempted, cat.earned,
       cat.totalWeightPct, cat.attemptedWeightPct,
       cat.totalWeightPct * cat.totalFraction AS totalContribution,
       cat.attemptedWeightPct * cat.attemptedFraction AS attemptedContribution,
       a.name AS assignmentName, a.pointVal, g.score,
       scg.totalGrade, scg.attemptedGrade
FROM cat
JOIN StudentClassGrade scg
  ON scg.studentId = cat.studentId AND scg.courseNum = cat.courseNum
 AND scg.term = cat.term AND scg.sectionNum = cat.sectionNum
LEFT JOIN Assignment a
  ON a.courseNum = cat.courseNum AND a.term = cat.term AND a.sectionNum = cat.sectionNum
 AND a.categoryName = cat.categoryName
LEFT JOIN Grade g
  ON g.studentId = cat.studentId AND g.courseNum = a.courseNum AND g.term = a.term
 AND g.sectionNum = a.sectionNum AND g.categoryName = a.categoryName
 AND g.assignmentName = a.name
ORDER BY cat.categoryName, a.name
```
The parameters are the username and the selected class's course, term and section. The query returns one row per
assignment (or one row with a NULL assignment for a category that has no assignments), and every row carries its
category's earned/possible/attempted points, its rescaled weight for each figure, its contribution to each figure,
and the student's two overall grades. Java prints the rows grouped by category and adds a subtotal line when the
category changes; it does not do any arithmetic.

How it implements section 4: `StudentCategoryScore` totals possible, attempted and earned points per category
(ungraded assignments simply have no Grade row, so they add to `possible` but not to `attempted` or `earned`).
`StudentCategoryWeighted` then decides which categories take part in each figure:
- **A category with no assignments** has `possible = 0`, so both `CASE` expressions give it a NULL fraction and a
  NULL rescaled weight. It is left out of the window `SUM` that the other weights are divided by, so the remaining
  weights are rescaled to sum to 100 for both figures.
- **A category with assignments but nothing attempted** has `possible > 0` but `attempted = 0`. It stays in the
  total grade (fraction 0, contributing 0 points) but gets NULL for the attempted fraction and weight, and is left
  out of the attempted-figure weight sum, so the attempted weights are rescaled again without it.

`StudentClassGrade` adds up `totalWeightPct * totalFraction` and `attemptedWeightPct * attemptedFraction`. `SUM` ignores NULLs, so a student with no
grades at all gets a total grade of 0 (every included category contributes 0) and an attempted grade of NULL,
which the program prints as `n/a`. The arithmetic is done in `DOUBLE` so MySQL's `DECIMAL` division does not cut off
digits partway through, and values are rounded to two places only when printed.

### gradebook
```sql
SELECT s.username, s.studentId, s.lastName, s.firstName,
       scg.totalGrade, scg.attemptedGrade
FROM Enrollments e
JOIN Student s ON s.studentId = e.studentId
LEFT JOIN StudentClassGrade scg
  ON scg.studentId = e.studentId AND scg.courseNum = e.courseNum
 AND scg.term = e.term AND scg.sectionNum = e.sectionNum
WHERE e.courseNum = ? AND e.term = ? AND e.sectionNum = ?
ORDER BY s.lastName, s.firstName, s.username
```
This lists every enrolled student with the two figures from `StudentClassGrade`, ordered by last name. It uses a
`LEFT JOIN` so that a student still appears (with `n/a`) in a class that has no categories yet. The edge cases are
handled in the views exactly as described above, so `gradebook` and `student-grades` always agree.

## Indexes
Besides the indexes MySQL creates for the primary keys, unique keys and foreign keys:
- `idx_student_name ON Student (lastName, firstName)`: serves the `ORDER BY s.lastName, s.firstName` in
  `gradebook` and `show-students`.
- `idx_class_term_course ON Class (term, courseNum)`: serves `list-classes` (ordered by term, then course) and
  `select-class` lookups within a term. The primary key starts with courseNum, so it can't serve term-first access.

The joins in the reporting views are already covered by key indexes: Categories, Assignment and Enrollments are
looked up by their class-key prefix, and Grade by its full primary key (studentId plus the assignment columns).

## How D7 is Enforced
D7 is enforced entirely by the schema. The `Grade` table stores the student ID, the class key
(courseNum, term, sectionNum) and the assignment's category and name, and has two foreign keys that share the class
columns:
- `FK_Grade_Enrollment (studentId, courseNum, term, sectionNum) REFERENCES Enrollments`
- `FK_Grade_Assignment (courseNum, term, sectionNum, categoryName, assignmentName) REFERENCES Assignment`

Because both use the same class columns, a grade can only be inserted if the student is enrolled in the same class
that owns the assignment; anything else fails with a foreign key error. The `grade` command still checks
enrollment first so it can print a clear message, but the database would reject the row either way. Dropping a
student from a class (deleting the Enrollments row) cascades to their grades in that class.

## Other Behavior Notes
- `add-student <username> <id> <last> <first>` runs as one transaction: creating the student or updating a changed
  name, and the enrollment, either all happen or none do. If the username already exists with a *different* student
  ID, it is reported as an error rather than changing the ID.
- `grade` replaces an existing grade. Points above the maximum are recorded with a warning; negative points are an error.
- `show-students <text>` matches the username, "First Last", or "Last, First", case-insensitively.
- `show-categories` shows each weight rescaled over all of the class's categories. The grade reports rescale only
  over the categories that take part in each figure, as described above.
- `list-classes` orders terms chronologically (year, then Wi/Sp/Su/Fa) rather than alphabetically.

## Known Limitations
- There are no commands to delete or rename classes, categories, assignments or students, or to drop a student.
- D2 says a class has "one or more" categories; that can't be enforced declaratively because the class must exist
  before its first category is added. A class with no categories shows `n/a` for both grades.
- Course numbers, terms and sections are stored as typed. Terms are expected in the `Fa26` form for
  chronological ordering; other formats still work but sort before them.
- Weights are stored as `DECIMAL(5,2)` and points/grades as `DECIMAL(6,2)`, so extra decimal places are rounded
  by MySQL and very large values are rejected with an error.

## AI Disclaimer:
Generative AI was used in this project.

### Milestone 1 Usage
Generative AI (Google Gemini) was used as a scaffolding tool during milestone 1. 
Specifically, it was consulted to format the initial SQL CREATE TABLE statements 
based on specifications and to generate a boilerplate Java JDBC connection test 
script for verifying database connection. All schema design decisions, 
primary/foreign key relationships, and application logic were reviewed, verified, 
and refined by us.

### Milestone 2 Usage
- Generative AI (Google Gemini - Jordan) was used to create the EnvLoader class. I felt this
  acceptable as the class has nothing to do with the content of the project
  (databases) and is only used to load private .env variables in order to protect 
  our public github repo from potential abuse.

- Generative AI (Claude - Aaron) was used to help diagnose and fix a problem found in
  milestone 1 schema. It found 3 things, which were loose CHECK constraints,
  a single name column on student instead of lastname / first and an error in
  computing total grade. I also used it to help framework/scaffold for listClasses,
  the error handling loops in main per command, and it wrote the formatting for printTable
  as I did not want to manually format it. 

- Generative AI (Kiro - Jordan) was used to convert our standalone java project to use Maven.
  I was specific with my prompt in that I did not want to it to change any of our java code 
  and that I only wanted it to convert the project to Maven. I worked around with it until I 
  was happy with how the Maven setup was done.

### Final Milstone Usage
- Generative AI (Kiro - Jordan) was used to restructure the program so that not all of the 
  code was in one big main file. I was specific in my prompt that it should not change any 
  of the code and was only to move code around.
-Generative AI (Claude - Aaron) Claude helped me make fixes to some existing commands as the new commands were implemented and fix spec issues that it idenfitied when I asked it to check our project against the rubric and requirments. It helped me move the show-categories and show assignments math into SQL and informed me I should switch to exact decimals and use upsert syntax in 'grade'. It also assisted heavily in writing the comments, as well as helped in writing the Readme. The AI usage policy also was copied in the prompt of it checking the project so it knew that nothing from data model, schema design, or grade-calculation queries was allowed to be written by AI. 