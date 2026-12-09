import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Class management: creating, listing, selecting and showing classes. */
public class ClassService {
    private final Session session;

    /**
     * Creates the service.
     * @param session shell state holding the selected class
     */
    public ClassService(Session session) {
        this.session = session;
    }

    /**
     * Adds a new class to the Class table.
     * @param conn MySQL Database connection
     * @param course course number, e.g. CS410
     * @param term course term, e.g. Fa26
     * @param section course section, e.g. 1
     * @param desc course description, e.g. Databases
     * @throws SQLException thrown if the SQL statement cannot be executed
     */
    public void newClass(Connection conn, String course, String term, String section, String desc) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(
                "INSERT INTO Class (courseNum, term, sectionNum, description) VALUES (?, ?, ?, ?)")) {
            pstmt.setString(1, course);
            pstmt.setString(2, term);
            pstmt.setString(3, section);
            pstmt.setString(4, desc);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: class \"" + course + " " + term + " " + section + "\" already exists");
                return;
            }
            throw e;
        }
        System.out.println("Added class " + course + " " + term + " " + section + " \"" + desc + "\"");
    }

    /**
     * Prints every class with its enrollment count, ordered by term (oldest first,
     * Wi < Sp < Su < Fa within a year) and then course number.
     * @param conn MySQL Database connection
     * @throws SQLException thrown if the query fails
     */
    public void listClasses(Connection conn) throws SQLException {
        String sql = """
            SELECT c.courseNum, c.term, c.sectionNum, c.description, COUNT(e.studentId) AS enrolled
            FROM Class c
            LEFT JOIN Enrollments e
              ON e.courseNum = c.courseNum AND e.term = c.term AND e.sectionNum = c.sectionNum
            GROUP BY c.courseNum, c.term, c.sectionNum, c.description
            ORDER BY CAST(SUBSTRING(c.term, 3) AS UNSIGNED),
                     FIELD(LEFT(c.term, 2), 'Wi', 'Sp', 'Su', 'Fa'),
                     c.courseNum, c.sectionNum
            """;
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[] {
                    rs.getString("courseNum"), rs.getString("term"), rs.getString("sectionNum"),
                    ConsoleUtil.nullToEmpty(rs.getString("description")), rs.getString("enrolled")
                });
            }
        }
        if (rows.isEmpty()) {
            System.out.println("(no classes yet)");
            return;
        }
        ConsoleUtil.printTable(new String[] {"Course", "Term", "Section", "Description", "Students"}, rows);
    }

    /**
     * Makes a class active. Matches on course, and optionally term and section.
     * With no term, only the most recent term that has the course is considered.
     * Fails (listing the candidates) if more than one class still matches.
     * @param conn MySQL Database connection
     * @param course course number (required)
     * @param term term, or null for "most recent"
     * @param section section, or null if not given
     * @throws SQLException thrown if the query fails
     */
    public void selectClass(Connection conn, String course, String term, String section) throws SQLException {
        String sql = """
            SELECT courseNum, term, sectionNum, description
            FROM Class
            WHERE courseNum = ?
              AND (? IS NULL OR term = ?)
              AND (? IS NULL OR sectionNum = ?)
            ORDER BY CAST(SUBSTRING(term, 3) AS UNSIGNED) DESC,
                     FIELD(LEFT(term, 2), 'Wi', 'Sp', 'Su', 'Fa') DESC,
                     sectionNum
            """;
        List<String[]> matches = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, course);
            pstmt.setString(2, term);
            pstmt.setString(3, term);
            pstmt.setString(4, section);
            pstmt.setString(5, section);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    matches.add(new String[] {
                        rs.getString("courseNum"), rs.getString("term"), rs.getString("sectionNum"),
                        ConsoleUtil.nullToEmpty(rs.getString("description"))
                    });
                }
            }
        }

        if (matches.isEmpty()) {
            System.out.println("error: no class matches the given course/term/section");
            return;
        }

        // Rows are newest-term-first; when no term was given, keep only the newest term.
        if (term == null) {
            String newestTerm = matches.get(0)[1];
            matches.removeIf(row -> !row[1].equals(newestTerm));
        }

        if (matches.size() > 1) {
            System.out.println("error: more than one class matches; be more specific. Candidates:");
            ConsoleUtil.printTable(new String[] {"Course", "Term", "Section", "Description"}, matches);
            return;
        }

        String[] chosen = matches.get(0);
        session.setSelectedClass(new String[] {chosen[0], chosen[1], chosen[2]});
        System.out.println("Selected " + chosen[0] + " " + chosen[1] + " section " + chosen[2]
                + (chosen[3].isEmpty() ? "" : " (" + chosen[3] + ")"));
    }

    /**
     * Shows the active class and how many students are enrolled in it.
     * @param conn MySQL Database connection
     * @throws SQLException thrown if the query fails
     */
    public void showClass(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        String sql = """
            SELECT c.description, COUNT(e.studentId) AS enrolled
            FROM Class c
            LEFT JOIN Enrollments e
              ON e.courseNum = c.courseNum AND e.term = c.term AND e.sectionNum = c.sectionNum
            WHERE c.courseNum = ? AND c.term = ? AND c.sectionNum = ?
            GROUP BY c.courseNum, c.term, c.sectionNum, c.description
            """;
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            session.bindClass(pstmt, 1);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Active class: " + selectedClass[0] + " " + selectedClass[1]
                            + " section " + selectedClass[2]);
                    System.out.println("Description:  " + ConsoleUtil.nullToEmpty(rs.getString("description")));
                    System.out.println("Enrolled:     " + rs.getInt("enrolled") + " student(s)");
                } else {
                    // The class was deleted behind our back.
                    session.setSelectedClass(null);
                    System.out.println("error: the selected class no longer exists; no class is selected");
                }
            }
        }
    }
}
