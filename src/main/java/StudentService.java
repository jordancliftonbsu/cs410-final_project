import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Student records and enrollment in the selected class. */
public class StudentService {
    private final Session session;

    public StudentService(Session session) {
        this.session = session;
    }

    /**
     * Adds a new student to the currently selected class. If the name of the student has changed from
     * what is on record, then the student's name is also updated.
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
        String sql = """
            SELECT lastName, firstName
            FROM Student
            WHERE username = ?
            """;
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) { // Student exists
                    String oldLast = rs.getString(1);
                    String oldFirst = rs.getString(2);
                    if (!oldLast.equals(last) || !oldFirst.equals(first)) { // Name has changed, update record
                        System.out.println("Student name has changed... updating record");
                        System.out.println("Previous (Last, First): \"" + oldLast + ", " + oldFirst + "\"");
                        updateStudentName(conn, username, last, first);
                    }
                } else { // Student doesn't exist, so create
                    newStudent(conn, username, studentId, last, first);
                }
            }
        }
        addStudent(conn, username);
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
        String[] selectedClass = session.getSelectedClass();
        int studentId = fetchStudentId(conn, username);
        if (studentId == -1) {
            return;
        }
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Enrollments (studentId, courseNum, term, sectionNum) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, studentId);
            pstmt.setString(2, selectedClass[0]);
            pstmt.setString(3, selectedClass[1]);
            pstmt.setString(4, selectedClass[2]);
            pstmt.executeUpdate();
            System.out.println("Student with username \"" + username + "\" added to class: \"" + selectedClass[0] + " " + selectedClass[1] +
            " section " + selectedClass[2] + "\"");
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: student with username \"" + username + "\" already in class \"" +
                selectedClass[0] + " " + selectedClass[1] + " " + selectedClass[2] + "\"");
                return;
            } else if (e.getErrorCode() == DbErrors.RECORD_DOES_NOT_EXIST) {
                System.out.println("error: student with username \"" + username + "\" does not exist");
                return;
            }
            throw e;
        }
    }

    /**
     * Creates a new student
     * @param conn MySQL Database connection
     * @param username Username of the new student
     * @param studentId Student ID of the new student
     * @param last Last name of the new student
     * @param first First name of the new student
     * @throws SQLException thrown if the query fails
     */
    private void newStudent(Connection conn, String username, int studentId, String last, String first) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Student (studentId, username, lastName, firstName) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, studentId);
            pstmt.setString(2, username);
            pstmt.setString(3, last);
            pstmt.setString(4, first);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: student with username \"" + username + "\" already exists");
                return;
            }
            throw e;
        }
    }

    /**
     * Updates a student's name
     * @param conn MySQL Database connection
     * @param username Username of the student
     * @param last Last name of the student
     * @param first First name of the student
     * @throws SQLException thrown if the query fails
     */
    private void updateStudentName(Connection conn, String username, String last, String first) throws SQLException {
        String sql = """
            UPDATE Student
            SET lastname = ?, firstname = ?
            WHERE username = ?;
            """;
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, last);
            pstmt.setString(2, first);
            pstmt.setString(3, username);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.RECORD_DOES_NOT_EXIST) {
                System.out.println("error: student with username \"" + username + "\" does not exist");
                return;
            }
            throw e;
        }
        System.out.println("Updated (Last, First): \"" + last + ", " + first + "\"");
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
     * @param conn MySQL Database connection
     * @param search Text to look for, or null to list every student in the class
     * @throws SQLException thrown if the query fails
     */
    public void showStudents(Connection conn, String search) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        boolean filter = search != null && !search.isEmpty();
        String sql = """
            SELECT s.username, s.studentId, s.lastName, s.firstName
            FROM Student s
            JOIN Enrollments e ON e.studentId = s.studentId
            WHERE e.courseNum = ? AND e.term = ? AND e.sectionNum = ?
            """ + (filter ? """
              AND (LOCATE(LOWER(?), LOWER(s.username)) > 0
                OR LOCATE(LOWER(?), LOWER(s.firstName)) > 0
                OR LOCATE(LOWER(?), LOWER(s.lastName)) > 0)
            """ : "") + """
            ORDER BY s.lastName, s.firstName
            """;
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);
            if (filter) {
                pstmt.setString(4, search);
                pstmt.setString(5, search);
                pstmt.setString(6, search);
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
