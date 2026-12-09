import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Recording grades for the selected class. */
public class GradeService {
    private final Session session;

    /**
     * Creates the service.
     * @param session shell state holding the selected class
     */
    public GradeService(Session session) {
        this.session = session;
    }

    /**
     * Records a grade, replacing any existing grade for the student and assignment
     * @param conn MySQL Database connection
     * @param assignment name of the assignment in the selected class
     * @param username the student's username
     * @param pointsText the points earned
     * @throws SQLException thrown if a query fails unexpectedly
     */
    public void grade(Connection conn, String assignment, String username, String pointsText) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        BigDecimal points = ConsoleUtil.parseNumber(pointsText, "points");
        if (points == null) {
            return;
        }
        if (points.signum() < 0) {
            System.out.println("error: points cannot be negative");
            return;
        }

        // Fetch the assignment and max points value
        String category;
        BigDecimal max;
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT categoryName, pointVal
                FROM Assignment
                WHERE courseNum = ? AND term = ? AND sectionNum = ? AND name = ?;""")) {
            session.bindClass(pstmt, 1);
            pstmt.setString(4, assignment);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("error: assignment \"" + assignment + "\" not found");
                    return;
                }
                category = rs.getString("categoryName");
                max = rs.getBigDecimal("pointVal");
            }
        }

        // Fetch the student
        int studentId;
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT s.studentId
                FROM Student s
                JOIN Enrollments e ON e.studentId = s.studentId
                WHERE s.username = ? AND e.courseNum = ? AND e.term = ? AND e.sectionNum = ?;""")) {
            pstmt.setString(1, username);
            session.bindClass(pstmt, 2);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("error: student \"" + username + "\" is not enrolled in the active class");
                    return;
                }
                studentId = rs.getInt("studentId");
            }
        }

        // Insert the grade
        try (PreparedStatement pstmt = conn.prepareStatement("""
                INSERT INTO Grade (studentId, courseNum, term, sectionNum, categoryName, assignmentName, score)
                VALUES (?, ?, ?, ?, ?, ?, ?) AS new
                ON DUPLICATE KEY UPDATE score = new.score;""")) {
            pstmt.setInt(1, studentId);
            session.bindClass(pstmt, 2);
            pstmt.setString(5, category);
            pstmt.setString(6, assignment);
            pstmt.setBigDecimal(7, points);
            pstmt.executeUpdate();
        }

        if (points.compareTo(max) > 0) {
            System.out.println("warning: " + points.toPlainString() + " exceeds the maximum of " + max.toPlainString() +
            " points for \"" + assignment + "\" (recorded anyway)");
        }
        System.out.println("Recorded grade of " + points.toPlainString() + " for \"" + username + "\" on \"" + assignment + "\"");
    }
}
