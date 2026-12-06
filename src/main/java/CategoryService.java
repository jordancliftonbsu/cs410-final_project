import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Assignment categories and assignments for the selected class. */
public class CategoryService {
    private final Session session;

    public CategoryService(Session session) {
        this.session = session;
    }

    /**
     * Adds a new category of assignment to the currently selected class
     * @param conn MySQL Database connection
     * @param name Name of the assignment category
     * @param weight Weight of assignment grades in this category
     * @throws SQLException thrown if the query fails
     */
    public void addCategory(Connection conn, String name, double weight) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Categories (courseNum, term, sectionNum, name, weight) VALUES (?, ?, ?, ?, ?)")) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);
            pstmt.setString(4, name);
            pstmt.setDouble(5, weight);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: class \"" + selectedClass[0] + " " + selectedClass[1] + " " +
                selectedClass[2] + "\" already has a category with name \"" + name + "\"");
                return;
            }
            throw e;
        }
        System.out.println("Added category \"" + name + "\" to class: \"" + selectedClass[0] + " " + selectedClass[1] +
        " " + selectedClass[2] + "\"");
    }

    /**
     * Adds an assignment to the currently selected class
     * @param conn MySQL Database connection
     * @param name Name of the assignment
     * @param category Category of the assignment
     * @param points How many points this assignment is worth
     * @param desc Description of the assignment
     * @throws SQLException thrown if the query fails
     */
    public void addAssignment(Connection conn, String name, String category, double points, String desc) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        try (PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO Assignment (courseNum, term, sectionNum, name, categoryName, description, pointVal) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);
            pstmt.setString(4, name);
            pstmt.setString(5, category);
            pstmt.setString(6, desc);
            pstmt.setDouble(7, points);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == DbErrors.DUPLICATE) {
                System.out.println("error: category \"" + category + "\" already has an assignment with name \"" + name + "\"");
                return;
            }
            throw e;
        }
        System.out.println("Added assignment \"" + name + "\" to category \"" + category + "\"");
    }

    public void showCategories(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();
        List<Double> weights = new ArrayList<>();
        List<String[]> rows = new ArrayList<>();
        List<String[]> rowsWithWeights = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT name, weight
                FROM Categories
                WHERE courseNum = ? AND term = ? AND sectionNum = ?;""")) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                rows.add(new String[] {
                    rs.getString("name"), rs.getString("weight")
                });
                weights.add(rs.getDouble("weight"));
            }
        }
        if (rows.isEmpty()) {
            System.out.println("(no categories yet)");
            return;
        }
        // Calculate weight percentages
        double total = 0.0;
        for (double w : weights) {
            total += w;
        }
        for (int i = 0; i < rows.size(); i++) {
            String[] currentRow = rows.get(i);
            double percentage = total == 0 ? 0.0 : (weights.get(i) / total) * 100;
            rowsWithWeights.add(new String[] {
                currentRow[0], currentRow[1], String.format("%.2f", percentage)
            });
        }
        ConsoleUtil.printTable(new String[] {"Category", "Weight", "Percentage"}, rowsWithWeights);
    }

    /**
     * Prints every assignment of the selected class grouped by category, with each
     * category's total possible points.
     * @param conn MySQL Database connection
     * @throws SQLException thrown if a query fails
     */
    public void showAssignments(Connection conn) throws SQLException {
        if (!session.requireClass()) {
            return;
        }
        String[] selectedClass = session.getSelectedClass();

        // Grab each category in the class
        List<String> categories = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT name
                FROM Categories
                WHERE courseNum = ? AND term = ? AND sectionNum = ?
                ORDER BY name;""")) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    categories.add(rs.getString("name"));
                }
            }
        }
        if (categories.isEmpty()) {
            System.out.println("(no categories yet)");
            return;
        }

        // Now get each assignment for each category
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement("""
                SELECT name, pointVal
                FROM Assignment
                WHERE courseNum = ? AND term = ? AND sectionNum = ? AND categoryName = ?
                ORDER BY name;""")) {
            pstmt.setString(1, selectedClass[0]);
            pstmt.setString(2, selectedClass[1]);
            pstmt.setString(3, selectedClass[2]);

            // For each cateogry that was collected in the first query, get the assignments in that category
            for (String category : categories) {
                pstmt.setString(4, category);
                double categoryTotal = 0.0;
                List<String[]> categoryRows = new ArrayList<>();
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        double points = rs.getDouble("pointVal");
                        categoryTotal += points;
                        categoryRows.add(new String[] {
                            category, rs.getString("name"), Double.toString(points), ""
                        });
                    }
                }
                if (categoryRows.isEmpty()) {
                    categoryRows.add(new String[] {category, "(no assignments)", "", ""});
                }
                categoryRows.get(categoryRows.size() - 1)[3] = Double.toString(categoryTotal);
                rows.addAll(categoryRows);
            }
        }
        ConsoleUtil.printTable(new String[] {"Category", "Assignment", "Points", "Category Total"}, rows);
    }
}
