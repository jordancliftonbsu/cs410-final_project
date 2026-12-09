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

    /** One-line explanation of each command, shown by "help <command>". */
    private static final Map<String, String> DESCRIPTION = new LinkedHashMap<>();
    static {
        DESCRIPTION.put("new-class", "Creates a class. Fails if that course/term/section already exists.");
        DESCRIPTION.put("list-classes", "Lists every class with its enrollment count, ordered by term then course.");
        DESCRIPTION.put("select-class", "Makes a class active. With only a course (or course and term) it picks the single" + System.lineSeparator()
                + "section in the most recent (or given) term, and lists the candidates if there are several.");
        DESCRIPTION.put("show-class", "Shows the active class and its enrollment count.");
        DESCRIPTION.put("show-categories", "Lists the active class's categories, their weights, and each weight rescaled to a percentage.");
        DESCRIPTION.put("add-category", "Adds a category to the active class. The weight must be a positive number.");
        DESCRIPTION.put("show-assignments", "Lists the active class's assignments grouped by category, with each category's total points.");
        DESCRIPTION.put("add-assignment", "Adds an assignment to an existing category of the active class. Points must be positive.");
        DESCRIPTION.put("add-student", "With all four arguments, creates the student if needed (updating a changed name) and enrolls" + System.lineSeparator()
                + "them in the active class. With just a username, enrolls an existing student.");
        DESCRIPTION.put("show-students", "Lists the active class's students, optionally only those whose username or name contains" + System.lineSeparator()
                + "the given text (case-insensitive).");
        DESCRIPTION.put("grade", "Records (or replaces) a student's grade on an assignment in the active class. Points above" + System.lineSeparator()
                + "the assignment's maximum are recorded with a warning; negative points are rejected.");
        DESCRIPTION.put("student-grades", "Shows one student's grades in the active class, grouped by category with subtotals," + System.lineSeparator()
                + "plus the total grade (ungraded work counts as zero) and attempted grade (graded work only).");
        DESCRIPTION.put("gradebook", "Shows every student in the active class with their total and attempted grades, by last name.");
        DESCRIPTION.put("help", "Lists the commands, or explains one of them.");
        DESCRIPTION.put("quit", "Closes the database connection and exits. End-of-input (Ctrl-D / Ctrl-Z) does the same.");
    }

    private final Session session;
    private final ClassService classes;
    private final CategoryService categories;
    private final StudentService students;
    private final GradeService grades;
    private final ReportService reports;

    /**
     * Creates the command processor and the services it dispatches to.
     * @param session shell state shared by every command
     */
    public CommandProcessor(Session session) {
        this.session = session;
        this.grades = new GradeService(session);
        this.reports = new ReportService(session);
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
                    categories.addCategory(conn, fullCommand[1], fullCommand[2]);
                }
            }
            case "add-assignment" -> {
                if (checkArgs(command, fullCommand, 4, 4)) {
                    categories.addAssignment(conn, fullCommand[1], fullCommand[2], fullCommand[3], fullCommand[4]);
                }
            }
            case "add-student" -> {
                if (fullCommand.length == 2) {
                    if (checkArgs(command, fullCommand, 1, 1)) {
                        students.addStudent(conn, fullCommand[1]);
                    }
                } else {
                    if (checkArgs(command, fullCommand, 4, 4)) {
                        Integer studentId = parseStudentId(fullCommand[2]);
                        if (studentId != null) {
                            students.addStudent(conn, fullCommand[1], studentId, fullCommand[3], fullCommand[4]);
                        }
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
            case "student-grades" -> {
                if (checkArgs(command, fullCommand, 1, 1)) {
                    reports.studentGrades(conn, fullCommand[1]);
                }
            }
            case "gradebook" -> {
                if (checkArgs(command, fullCommand, 0, 0)) {
                    reports.gradebook(conn);
                }
            }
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
     * Parses a student ID typed by the user, printing an error if it is not a positive whole number.
     * @param text the text to parse
     * @return the student ID, or null if it was not valid
     */
    private static Integer parseStudentId(String text) {
        try {
            int id = Integer.parseInt(text);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            // fall through to the error below
        }
        System.out.println("error: student ID must be a positive whole number, got \"" + text + "\"");
        return null;
    }

    /**
     * Prints usage for one command, or the whole command list if none is given.
     * @param command a command name, or null for all
     */
    private static void help(String command) {
        if (command == null) {
            System.out.println("Commands:");
            for (String usage : USAGE.values()) {
                System.out.println("  " + usage.replace("\n", "\n  "));
            }
        } else if (USAGE.containsKey(command) || "exit".equals(command)) {
            printUsage(command);
            System.out.println(DESCRIPTION.get("exit".equals(command) ? "quit" : command));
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
            System.out.println("usage: " + usage.replace("\n", "\n       "));
        }
    }
}
