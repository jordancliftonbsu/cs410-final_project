import java.sql.SQLException;

/** MySQL error codes and their user-facing descriptions. */
public final class DbErrors {
    public static final int DUPLICATE = 1062;
    public static final int RECORD_DOES_NOT_EXIST = 1452;

    private DbErrors() {
    }

    /**
     * Turns a database exception a user can cause into a one-line message.
     * @param e the exception
     * @return text for an "error:" line
     */
    public static String describe(SQLException e) {
        return switch (e.getErrorCode()) {
            case DUPLICATE -> "that already exists";
            case 3819 -> "a value violates a constraint (check the numbers you gave)";
            case RECORD_DOES_NOT_EXIST -> "a referenced record does not exist";
            case 1406 -> "a value is too long";
            case 1264 -> "a number is out of range (too large)";
            default -> e.getMessage();
        };
    }
}
