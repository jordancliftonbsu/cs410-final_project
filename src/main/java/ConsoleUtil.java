import java.util.List;

/** Output formatting helpers. */
public final class ConsoleUtil {
    private ConsoleUtil() {
    }

    /**
     * Prints rows as an aligned, left-justified table with a header and rule.
     * @param headers column titles
     * @param rows the data; each row has one string per column
     */
    public static void printTable(String[] headers, List<String[]> rows) {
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
            fmt.append(i == 0 ? "" : "  ").append("%-").append(widths[i]).append("s");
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
}
