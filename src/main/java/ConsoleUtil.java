import java.math.BigDecimal;
import java.util.List;

/** Output formatting helpers. */
public final class ConsoleUtil {
    /** Not instantiable; all methods are static. */
    private ConsoleUtil() {
    }

    /**
     * Prints rows as an aligned, left-justified table with a header and rule.
     * @param headers column titles
     * @param rows the data; each row has one string per column
     */
    public static void printTable(String[] headers, List<String[]> rows) {
        printTableRightAligned(headers, rows);
    }

    /**
     * Prints rows as an aligned table with a header and rule. Columns are left-justified
     * except the ones listed, which are right-justified (for numbers).
     * @param headers column titles
     * @param rows the data; each row has one string per column
     * @param rightColumns indexes of the columns to right-justify
     */
    public static void printTableRightAligned(String[] headers, List<String[]> rows, int... rightColumns) {
        int[] widths = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            widths[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                widths[i] = Math.max(widths[i], row[i].length());
            }
        }
        StringBuilder fmt = new StringBuilder();
        StringBuilder rule = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            boolean right = false;
            for (int col : rightColumns) {
                if (col == i) {
                    right = true;
                }
            }
            fmt.append(i == 0 ? "" : "  ").append(right ? "%" : "%-").append(widths[i]).append("s");
            rule.append(i == 0 ? "" : "  ").append("-".repeat(widths[i]));
        }
        fmt.append("%n");
        System.out.printf(fmt.toString(), (Object[]) headers);
        System.out.println(rule);
        for (String[] row : rows) {
            System.out.printf(fmt.toString(), (Object[]) row);
        }
    }

    /**
     * Returns the empty string for null, so nullable columns print cleanly.
     * @param s a possibly-null string
     * @return s, or "" if s was null
     */
    public static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * Parses a number typed by the user, printing an error if it is not a number.
     * @param text the text to parse
     * @param what what the number is, for the error message (e.g. "points")
     * @return the number, or null if the text was not a number
     */
    public static BigDecimal parseNumber(String text, String what) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            System.out.println("error: " + what + " must be a number, got \"" + text + "\"");
            return null;
        }
    }

    /**
     * Parses a number typed by the user that must be greater than zero, printing an error if not.
     * @param text the text to parse
     * @param what what the number is, for the error message (e.g. "weight")
     * @return the number, or null if it was not a positive number
     */
    public static BigDecimal parsePositive(String text, String what) {
        BigDecimal value = parseNumber(text, what);
        if (value != null && value.signum() <= 0) {
            System.out.println("error: " + what + " must be a positive number, got \"" + text + "\"");
            return null;
        }
        return value;
    }
}
