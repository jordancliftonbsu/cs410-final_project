import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Mutable shell state: the active class and whether the user asked to quit. */
public class Session {
    /** The active class as {courseNum, term, sectionNum}, or null if none is selected. */
    private String[] selectedClass = null;
    private boolean exit = false;

    public String[] getSelectedClass() {
        return selectedClass;
    }

    public void setSelectedClass(String[] selectedClass) {
        this.selectedClass = selectedClass;
    }

    public boolean isExit() {
        return exit;
    }

    public void requestExit() {
        exit = true;
    }

    /**
     * Checks that a class is selected, printing an error if not.
     * @return true if a class is selected
     */
    public boolean requireClass() {
        if (selectedClass == null) {
            System.out.println("error: no class selected (use select-class first)");
            return false;
        }
        return true;
    }

    /**
     * Binds the selected class's course, term and section to three consecutive parameters.
     * @param pstmt the statement to bind
     * @param startIndex index of the first of the three parameters
     * @throws SQLException thrown if binding fails
     */
    public void bindClass(PreparedStatement pstmt, int startIndex) throws SQLException {
        pstmt.setString(startIndex, selectedClass[0]); // CourseNum
        pstmt.setString(startIndex + 1, selectedClass[1]); // Term
        pstmt.setString(startIndex + 2, selectedClass[2]); // Section
    }

    /**
     * Prompt shown before each command; includes the active class if there is one.
     * @return the prompt string
     */
    public String prompt() {
        if (selectedClass == null) {
            return "gradebook> ";
        }
        return "gradebook [" + selectedClass[0] + " " + selectedClass[1] + " " + selectedClass[2] + "]> ";
    }
}
