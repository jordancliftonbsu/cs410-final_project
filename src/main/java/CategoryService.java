import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Assignment categories and assignments for the selected class. */
public class CategoryService {
    private final Session session;

    /**
     * Creates the service.
     * @param session shell state holding the selected class
     */
    public CategoryService(Session session) {
        this.session = session;
    }

    /**
     * Adds a new category of assignment to the currently selected class
     * @param conn MySQL Database connection
     * @param name Name of the assignment category
     * @param weightText Weight of assignment grades in this category, as typed by the user
     * @throws SQLException thrown if the query fails
     */
    public void addCategory(Connection conn, String name, String weightText) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        BigDecimal weight = ConsoleUtil.parsePositive(weightText, "weight");
        if (weight == null) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Categories (courseNum, term, sectionNum, name, weight) VALUES (?, ?, ?, ?, ?)")) {
            session.bindClass(pstmt, 1);
            pstmt.setString(4, name);
            pstmt.setBigDecimal(5, weight);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: class \"" + selectedClass[0] + " " + selectedClass[1] + " " +
                selectedClass[2] + "\" already has a category with name \"" + name + "\"");
                return;
            }
            throw e;
        }
        System.out.println("Added category \"" + name + "\" (weight " + weight.toPlainString() + ") to class: \"" +
        selectedClass[0] + " " + selectedClass[1] + " " + selectedClass[2] + "\"");
    }

    /**
     * Adds an assignment to the currently selected class
     * @param conn MySQL Database connection
     * @param name Name of the assignment
     * @param category Category of the assignment
     * @param pointsText How many points this assignment is worth, as typed by the user
     * @param desc Description of the assignment
     * @throws SQLException thrown if the query fails
     */
    public void addAssignment(Connection conn, String name, String category, String pointsText, String desc) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        BigDecimal points = ConsoleUtil.parsePositive(pointsText, "points");
        if (points == null) {
            return;
        }
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Assignment (courseNum, term, sectionNum, name, categoryName, description, pointVal) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            session.bindClass(pstmt, 1);
            pstmt.setString(4, name);
            pstmt.setString(5, category);
            pstmt.setString(6, desc);
            pstmt.setBigDecimal(7, points);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: the active class already has an assignment with name \"" + name + "\"");
                return;
            } else if (e.getErrorCode() == DbErrors.RECORD_DOES_NOT_EXIST) {
                System.out.println("error: category \"" + category + "\" does not exist in the active class");
                return;
            }
            throw e;
        }
        System.out.println("Added assignment \"" + name + "\" (" + points.toPlainString() + " points) to category \"" + category + "\"");
    }

    /**
     * Prints the selected class's categories with their weights and the percentage each one is
     * worth once the weights are rescaled to sum to 100 (computed by the query).
     * @param conn MySQL Database connection
     * @throws SQLException thrown if the query fails
     */
    public void showCategories(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT name, weight,
                       CAST(weight AS DOUBLE) * 100 / SUM(weight) OVER () AS percentage
                FROM Categories
                WHERE courseNum = ? AND term = ? AND sectionNum = ?
                ORDER BY name""")) {
            session.bindClass(pstmt, 1);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[] {
                        rs.getString("name"), rs.getString("weight"),
                        String.format("%.2f", rs.getDouble("percentage"))
                    });
                }
            }
        }
        if (rows.isEmpty()) {
            System.out.println("(no categories yet)");
            return;
        }
        ConsoleUtil.printTableRightAligned(new String[] {"Category", "Weight", "Percentage"}, rows, 1, 2);
    }

    /**
     * Prints every assignment of the selected class grouped by category, with each
     * category's total possible points (summed by the query).
     * @param conn MySQL Database connection
     * @throws SQLException thrown if a query fails
     */
    public void showAssignments(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT c.name AS categoryName, a.name AS assignmentName, a.pointVal, a.description,
                       COALESCE(SUM(a.pointVal) OVER (PARTITION BY c.name), 0) AS categoryTotal
                FROM Categories c
                LEFT JOIN Assignment a
                  ON a.courseNum = c.courseNum AND a.term = c.term AND a.sectionNum = c.sectionNum
                 AND a.categoryName = c.name
                WHERE c.courseNum = ? AND c.term = ? AND c.sectionNum = ?
                ORDER BY c.name, a.name""")) {
            session.bindClass(pstmt, 1);
            try (ResultSet rs = pstmt.executeQuery()) {
                String currentCategory = null;
                String categoryTotal = null;
                while (rs.next()) {
                    String category = rs.getString("categoryName");
                    // When the category changes, close off the previous one with its total
                    if (!category.equals(currentCategory)) {
                        if (currentCategory != null) {
                            rows.add(new String[] {"", "  total possible", categoryTotal, ""});
                        }
                        currentCategory = category;
                        categoryTotal = rs.getString("categoryTotal");
                    }
                    String assignment = rs.getString("assignmentName");
                    if (assignment == null) {
                        rows.add(new String[] {category, "(no assignments)", "", ""});
                    } else {
                        rows.add(new String[] {
                            category, assignment, rs.getString("pointVal"),
                            ConsoleUtil.nullToEmpty(rs.getString("description"))
                        });
                    }
                }
                if (currentCategory != null) {
                    rows.add(new String[] {"", "  total possible", categoryTotal, ""});
                }
            }
        }
        if (rows.isEmpty()) {
            System.out.println("(no categories yet)");
            return;
        }
        ConsoleUtil.printTableRightAligned(new String[] {"Category", "Assignment", "Points", "Description"}, rows, 2);
    }
}
