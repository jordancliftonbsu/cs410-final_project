import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Grade reports for the selected class: student-grades and gradebook. */
public class ReportService {
    /**
     * The student-grades query. One row per assignment of the class (or one row for a category
     * with no assignments), each carrying its category's subtotals and the student's two overall
     * grades. All the math comes from the StudentCategoryWeighted / StudentClassGrade views.
     */
    public static final String STUDENT_GRADES_SQL = """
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
        """;

    /** The gradebook query: every enrolled student with both overall grades, by last name. */
    public static final String GRADEBOOK_SQL = """
        SELECT s.username, s.studentId, s.lastName, s.firstName,
               scg.totalGrade, scg.attemptedGrade
        FROM Enrollments e
        JOIN Student s ON s.studentId = e.studentId
        LEFT JOIN StudentClassGrade scg
          ON scg.studentId = e.studentId AND scg.courseNum = e.courseNum
         AND scg.term = e.term AND scg.sectionNum = e.sectionNum
        WHERE e.courseNum = ? AND e.term = ? AND e.sectionNum = ?
        ORDER BY s.lastName, s.firstName, s.username
        """;

    private final Session session;

    /**
     * Creates the service.
     * @param session shell state holding the selected class
     */
    public ReportService(Session session) {
        this.session = session;
    }

    /**
     * Prints one student's grades in the selected class: every assignment grouped by category
     * (ungraded ones marked), a subtotal per category, and the total and attempted grades.
     * @param conn MySQL Database connection
     * @param username the student's username
     * @throws SQLException thrown if a query fails
     */
    public void studentGrades(Connection conn, String username) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();

        // Make sure the student is enrolled, and grab their name for the header
        String fullName;
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT s.lastName, s.firstName, s.studentId
                FROM Student s
                JOIN Enrollments e ON e.studentId = s.studentId
                WHERE s.username = ? AND e.courseNum = ? AND e.term = ? AND e.sectionNum = ?""")) {
            pstmt.setString(1, username);
            session.bindClass(pstmt, 2);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("error: student \"" + username + "\" is not enrolled in the active class");
                    return;
                }
                fullName = rs.getString("firstName") + " " + rs.getString("lastName")
                        + " (" + username + ", ID " + rs.getInt("studentId") + ")";
            }
        }

        System.out.println("Grades for " + fullName + " in " + selectedClass[0] + " "
                + selectedClass[1] + " section " + selectedClass[2]);

        List<String[]> rows = new ArrayList<>();
        String overallTotal = null;
        String overallAttempted = null;
        try (PreparedStatement pstmt = conn.prepareStatement(STUDENT_GRADES_SQL)) {
            pstmt.setString(1, username);
            session.bindClass(pstmt, 2);
            try (ResultSet rs = pstmt.executeQuery()) {
                String currentCategory = null;
                String[] subtotal = null;
                while (rs.next()) {
                    String category = rs.getString("categoryName");
                    if (!category.equals(currentCategory)) {
                        // Finish the previous category with its subtotal line
                        if (subtotal != null) {
                            rows.add(subtotal);
                            rows.add(blankRow());
                        }
                        currentCategory = category;
                        subtotal = new String[] {
                            "", "  subtotal",
                            rs.getString("earned") + " / " + rs.getString("possible")
                                + "  (attempted " + rs.getString("attempted") + ")",
                            "weight " + rs.getString("weight"),
                            pct(rs, "totalWeightPct") + " -> " + pct(rs, "totalContribution"),
                            pct(rs, "attemptedWeightPct") + " -> " + pct(rs, "attemptedContribution")
                        };
                    }
                    String assignment = rs.getString("assignmentName");
                    if (assignment == null) {
                        rows.add(new String[] {category, "(no assignments)", "", "", "", ""});
                    } else {
                        String score = rs.getString("score");
                        rows.add(new String[] {
                            category, assignment,
                            (score == null ? "ungraded" : score) + " / " + rs.getString("pointVal"),
                            "", "", ""
                        });
                    }
                    overallTotal = pct(rs, "totalGrade");
                    overallAttempted = pct(rs, "attemptedGrade");
                }
                if (subtotal != null) {
                    rows.add(subtotal);
                }
            }
        }

        if (rows.isEmpty()) {
            System.out.println("(this class has no categories yet)");
            return;
        }
        ConsoleUtil.printTable(new String[] {
            "Category", "Assignment", "Score", "Weight", "Total: wt% -> pts", "Attempted: wt% -> pts"
        }, rows);
        System.out.println();
        System.out.println("Total grade:     " + overallTotal);
        System.out.println("Attempted grade: " + overallAttempted);
    }

    /**
     * Prints every student in the selected class with their total and attempted grades,
     * ordered by last name.
     * @param conn MySQL Database connection
     * @throws SQLException thrown if the query fails
     */
    public void gradebook(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(GRADEBOOK_SQL)) {
            session.bindClass(pstmt, 1);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[] {
                        rs.getString("username"), Integer.toString(rs.getInt("studentId")),
                        rs.getString("lastName"), rs.getString("firstName"),
                        pct(rs, "totalGrade"), pct(rs, "attemptedGrade")
                    });
                }
            }
        }
        if (rows.isEmpty()) {
            System.out.println("(no students yet)");
            return;
        }
        ConsoleUtil.printTableRightAligned(new String[] {
            "Username", "Student ID", "Last", "First", "Total", "Attempted"
        }, rows, 4, 5);
    }

    /**
     * Formats a nullable numeric column to two decimal places, or "n/a" if it is NULL
     * (an excluded category or an undefined attempted grade).
     * @param rs the result set positioned on a row
     * @param column the column name
     * @return the formatted value
     * @throws SQLException thrown if the column cannot be read
     */
    private static String pct(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? "n/a" : String.format("%.2f", value);
    }

    /**
     * Returns an empty table row, used to space out categories.
     * @return a row of six empty cells
     */
    private static String[] blankRow() {
        return new String[] {"", "", "", "", "", ""};
    }
}
