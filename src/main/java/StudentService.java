import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Student records and enrollment in the selected class. */
public class StudentService {
    private final Session session;

    /**
     * Creates the service.
     * @param session shell state holding the selected class
     */
    public StudentService(Session session) {
        this.session = session;
    }

    /**
     * Adds a student to the currently selected class, creating the student first if they don't
     * exist. If the student exists and the name has changed from what is on record, the
     * student's name is updated and a warning is printed. The name update/creation and the
     * enrollment are done in one transaction, so a failed enrollment leaves nothing changed.
     * @param conn MySQL Database connection
     * @param username Username of the student
     * @param studentId Student ID of the student
     * @param last Last name of the student
     * @param first First name of the student
     * @throws SQLException thrown if the query fails
     */
    public void addStudent(Connection conn, String username, int studentId, String last, String first) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        conn.setAutoCommit(false);
        try {
            boolean ok;
            String nameWarning = null;
            String sql = """
                SELECT studentId, lastName, firstName
                FROM Student
                WHERE username = ?
                FOR UPDATE
                """;
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, username);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) { // Student exists
                        int oldId = rs.getInt(1);
                        String oldLast = rs.getString(2);
                        String oldFirst = rs.getString(3);
                        if (oldId != studentId) {
                            System.out.println("error: username \"" + username + "\" already belongs to student ID " + oldId);
                            ok = false;
                        } else if (!oldLast.equals(last) || !oldFirst.equals(first)) { // Name has changed, update record
                            ok = updateStudentName(conn, username, last, first);
                            nameWarning = "warning: name for \"" + username + "\" changed from \"" + oldLast + ", "
                                    + oldFirst + "\" to \"" + last + ", " + first + "\"";
                        } else {
                            ok = true;
                        }
                    } else { // Student doesn't exist, so create
                        ok = newStudent(conn, username, studentId, last, first);
                    }
                }
            }
            ok = ok && enroll(conn, username, studentId);
            if (ok) {
                conn.commit();
                // Only report the name change once it has actually been saved
                if (nameWarning != null) {
                    System.out.println(nameWarning);
                }
            } else {
                conn.rollback();
            }
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /**
     * Adds an existing student to the curently selected class.
     * @param conn MySQL Databse connection
     * @param username Username of the student
     * @throws SQLException thrown if the query fails
     */
    public void addStudent(Connection conn, String username) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        int studentId = fetchStudentId(conn, username);
        if (studentId == -1) {
            return;
        }
        enroll(conn, username, studentId);
    }

    /**
     * Enrolls a student in the currently selected class.
     * @param conn MySQL Database connection
     * @param username Username of the student (for messages)
     * @param studentId Student ID of the student
     * @return true if the student was enrolled, false if an error was printed
     * @throws SQLException thrown if the query fails
     */
    private boolean enroll(Connection conn, String username, int studentId) throws SQLException {
        String[] selectedClass = session.getSelectedClass();
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Enrollments (studentId, courseNum, term, sectionNum) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, studentId);
            session.bindClass(pstmt, 2);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: student with username \"" + username + "\" already in class \"" +
                selectedClass[0] + " " + selectedClass[1] + " " + selectedClass[2] + "\"");
                return false;
            } else if (e.getErrorCode() == DbErrors.RECORD_DOES_NOT_EXIST) {
                System.out.println("error: student with username \"" + username + "\" does not exist");
                return false;
            }
            throw e;
        }
        System.out.println("Student with username \"" + username + "\" added to class: \"" + selectedClass[0] + " " + selectedClass[1] +
        " section " + selectedClass[2] + "\"");
        return true;
    }

    /**
     * Creates a new student
     * @param conn MySQL Database connection
     * @param username Username of the new student
     * @param studentId Student ID of the new student
     * @param last Last name of the new student
     * @param first First name of the new student
     * @return true if the student was created, false if an error was printed
     * @throws SQLException thrown if the query fails
     */
    private boolean newStudent(Connection conn, String username, int studentId, String last, String first) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Student (studentId, username, lastName, firstName) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, studentId);
            pstmt.setString(2, username);
            pstmt.setString(3, last);
            pstmt.setString(4, first);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                // The username was checked already, so the student ID is the duplicate
                System.out.println("error: student ID " + studentId + " already belongs to a different username");
                return false;
            }
            throw e;
        }
        System.out.println("Created student \"" + username + "\" (" + last + ", " + first + ", ID " + studentId + ")");
        return true;
    }

    /**
     * Updates a student's name
     * @param conn MySQL Database connection
     * @param username Username of the student
     * @param last New last name of the student
     * @param first New first name of the student
     * @return true if the name was updated, false if an error was printed
     * @throws SQLException thrown if the query fails
     */
    private boolean updateStudentName(Connection conn, String username, String last, String first) throws SQLException {
        String sql = """
            UPDATE Student
            SET lastName = ?, firstName = ?
            WHERE username = ?;
            """;
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, last);
            pstmt.setString(2, first);
            pstmt.setString(3, username);
            if (pstmt.executeUpdate() == 0) {
                System.out.println("error: student with username \"" + username + "\" does not exist");
                return false;
            }
        }
        return true;
    }

    /**
     * Given a student's username, returns their student ID
     * @param conn MySQL Database connection
     * @param username The student's username
     * @return The student's Student ID, or -1 if there is no such student
     * @throws SQLException thrown if the query fails
     */
    private int fetchStudentId(Connection conn, String username) throws SQLException {
        int studentId = -1;
        String sql = """
            SELECT studentId
            FROM Student
            WHERE username = ?
            """;
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) { // Student exists, grab Id
                    studentId = rs.getInt(1);
                } else { // Student doesn't exist, return error message
                    System.out.println("error: student with username \"" + username + "\" does not exist");
                }
            }
        }
        return studentId;
    }

    /**
     * Lists the students in the currently selected class. If a search string is given, only
     * students whose username, first name, last name, or full name contains it are listed
     * (case-insensitive). With no search string the filter parameter is NULL and matches everyone.
     * @param conn MySQL Database connection
     * @param search Text to look for, or null to list every student in the class
     * @throws SQLException thrown if the query fails
     */
    public void showStudents(Connection conn, String search) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        boolean filter = search != null && !search.isEmpty();
        String sql = """
            SELECT s.username, s.studentId, s.lastName, s.firstName
            FROM Student s
            JOIN Enrollments e ON e.studentId = s.studentId
            WHERE e.courseNum = ? AND e.term = ? AND e.sectionNum = ?
              AND (? IS NULL
                OR LOCATE(LOWER(?), LOWER(s.username)) > 0
                OR LOCATE(LOWER(?), LOWER(CONCAT(s.firstName, ' ', s.lastName))) > 0
                OR LOCATE(LOWER(?), LOWER(CONCAT(s.lastName, ', ', s.firstName))) > 0)
            ORDER BY s.lastName, s.firstName
            """;
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            session.bindClass(pstmt, 1);
            for (int i = 4; i <= 7; i++) {
                pstmt.setString(i, filter ? search : null);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[] {
                        rs.getString("username"), Integer.toString(rs.getInt("studentId")),
                        rs.getString("lastName"), rs.getString("firstName")
                    });
                }
            }
        }
        if (rows.isEmpty()) {
            if (filter) {
                System.out.println("(no matching students)");
            } else {
                System.out.println("(no students yet)");
            }
            return;
        }
        ConsoleUtil.printTable(new String[] {"Username", "Student ID", "Last", "First"}, rows);
    }
}
