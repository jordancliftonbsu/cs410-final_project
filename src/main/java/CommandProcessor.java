import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses command lines, checks arguments, and dispatches to the services. */
public class CommandProcessor {
    /** Usage text for each command, in the order help lists them. */
    private static final Map<String, String> USAGE = new LinkedHashMap<>();
    static {
        USAGE.put("new-class", "new-class <course> <term> <section> \"<description>\"");
        USAGE.put("list-classes", "list-classes");
        USAGE.put("select-class", "select-class <course> [<term>] [<section>]");
        USAGE.put("show-class", "show-class");
        USAGE.put("show-categories", "show-categories");
        USAGE.put("add-category", "add-category <name> <weight>");
        USAGE.put("show-assignments", "show-assignments");
        USAGE.put("add-assignment", "add-assignment <name> <category> <points> \"<description>\"");
        USAGE.put("add-student",    """
                                 add-student <username> <student-id> <last> <first>   (new student)
                                 add-student <username>                               (existing student)""");
        USAGE.put("show-students", "show-students [<string>]");
        USAGE.put("grade", "grade <assignment> <username> <points>");
        USAGE.put("student-grades", "student-grades <username>");
        USAGE.put("gradebook", "gradebook");
        USAGE.put("help", "help [<command>]");
        USAGE.put("quit", "quit   (also: exit)");
    }

    private final Session session;
    private final ClassService classes;
    private final CategoryService categories;
    private final StudentService students;
    private final GradeService grades;

    public CommandProcessor(Session session) {
        this.session = session;
        this.grades = new GradeService(session);
        this.classes = new ClassService(session);
        this.categories = new CategoryService(session);
        this.students = new StudentService(session);
    }

    /**
     * Splits a line into tokens, treating double-quoted text as a single token.
     * @param line the string that was provided by the user
     * @return array of tokens; empty if the line was blank
     */
    public static String[] parseCommand(String line) {
        List<String> tokens = new ArrayList<>();

        // The first capture group captures words inside of double quotes
        // The second capture group captures words not inside quotes
        Matcher matcher = Pattern.compile("\"([^\"]*)\"|(\\S+)").matcher(line);

        while (matcher.find()) {
            if (matcher.group(1) != null) {
                tokens.add(matcher.group(1));
            } else {
                tokens.add(matcher.group(2));
            }
        }

        return tokens.toArray(String[]::new);
    }

    /**
     * Executes one tokenized command and prints the result. User mistakes are reported
     * with an "error:" line; only unexpected database failures are thrown to the caller.
     * @param conn MySQL Database connection
     * @param fullCommand the tokenized command, fullCommand[0] being the command name
     * @throws SQLException thrown if a database call fails unexpectedly
     */
    public void executeCommand(Connection conn, String[] fullCommand) throws SQLException {
        String command = fullCommand[0];
        switch (command) {
            case "new-class" -> {
                if (checkArgs(command, fullCommand, 4, 4)) {
                    classes.newClass(conn, fullCommand[1], fullCommand[2], fullCommand[3], fullCommand[4]);
                }
            }
            case "list-classes" -> {
                if (checkArgs(command, fullCommand, 0, 0)) {
                    classes.listClasses(conn);
                }
            }
            case "select-class" -> {
                if (checkArgs(command, fullCommand, 1, 3)) {
                    String term = fullCommand.length > 2 ? fullCommand[2] : null;
                    String section = fullCommand.length > 3 ? fullCommand[3] : null;
                    classes.selectClass(conn, fullCommand[1], term, section);
                }
            }
            case "show-class" -> {
                if (checkArgs(command, fullCommand, 0, 0)) {
                    classes.showClass(conn);
                }
            }
            case "add-category" -> {
                if (checkArgs(command, fullCommand, 2, 2)) {
                    categories.addCategory(conn, fullCommand[1], Double.parseDouble(fullCommand[2]));
                }
            }
            case "add-assignment" -> {
                if (checkArgs(command, fullCommand, 4, 4)) {
                    categories.addAssignment(conn, fullCommand[1], fullCommand[2], Double.parseDouble(fullCommand[3]), fullCommand[4]);
                }
            }
            case "add-student" -> {
                if (fullCommand.length == 2) {
                    if (checkArgs(command, fullCommand, 1, 1)) {
                        students.addStudent(conn, fullCommand[1]);
                    }
                } else {
                    if (checkArgs(command, fullCommand, 4, 4)) {
                        students.addStudent(conn, fullCommand[1], Integer.parseInt(fullCommand[2]), fullCommand[3], fullCommand[4]);
                    }
                }
            }
            case "show-categories" -> {
                if (checkArgs(command, fullCommand, 0, 0)) {
                    categories.showCategories(conn);
                }
            }
            case "show-assignments" -> {
                if (checkArgs(command, fullCommand, 0, 0)) {
                    categories.showAssignments(conn);
                }
            }
            case "show-students" -> {
                if (fullCommand.length == 1) {
                    if (checkArgs(command, fullCommand, 0, 0)) {
                        students.showStudents(conn, null);
                    }
                } else {
                    if (checkArgs(command, fullCommand, 1, 1)) {
                        students.showStudents(conn, fullCommand[1]);
                    }
                }
            }
            case "grade" -> {
                if (checkArgs(command, fullCommand, 3, 3)) {
                    grades.grade(conn, fullCommand[1], fullCommand[2], fullCommand[3]);
                }
            }
            case "student-grades", "gradebook" -> notImplemented(command);
            case "help" -> {
                if (checkArgs(command, fullCommand, 0, 1)) {
                    help(fullCommand.length > 1 ? fullCommand[1] : null);
                }
            }
            case "quit", "exit" -> {
                System.out.println("Exiting...");
                session.requestExit();
            }
            default -> System.out.println("error: unknown command \"" + command + "\" (type 'help')");
        }
    }

    /**
     * Checks a command's argument count, printing an error and its usage if wrong.
     * @param command the command name
     * @param args the full tokenized command (args[0] is the command itself)
     * @param min minimum number of arguments after the command name
     * @param max maximum number of arguments after the command name
     * @return true if the count is acceptable
     */
    private static boolean checkArgs(String command, String[] args, int min, int max) {
        int given = args.length - 1;
        if (given < min || given > max) {
            System.out.println("error: wrong number of arguments for \"" + command + "\"");
            printUsage(command);
            return false;
        }
        return true;
    }

    /**
     * Prints a one-line error for the commands that exist in the spec but are not built yet.
     * @param command the command name
     */
    private static void notImplemented(String command) {
        System.out.println("error: \"" + command + "\" is not implemented yet");
    }

    /**
     * Prints usage for one command, or the whole command list if none is given.
     * @param command a command name, or null for all
     */
    private static void help(String command) {
        if (command == null) {
            System.out.println("Commands:");
            for (String usage : USAGE.values()) {
                System.out.println("  " + usage);
            }
        } else if (USAGE.containsKey(command)) {
            printUsage(command);
        } else {
            System.out.println("error: unknown command \"" + command + "\"");
        }
    }

    /**
     * Prints the usage line for a command.
     * @param command the command name
     */
    public static void printUsage(String command) {
        String key = "exit".equals(command) ? "quit" : command;
        String usage = USAGE.get(key);
        if (usage != null) {
            System.out.println("usage: " + usage);
        }
    }
}
