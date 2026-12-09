import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Scanner;

/** Entry point: connects to MySQL and runs the command loop. */
public class GradebookManager {
    static {
        EnvLoader.loadEnv("config.properties");
    }

    private static final String URL = EnvLoader.get("DB_URL");
    private static final String USER = EnvLoader.get("DB_USER");
    private static final String PASSWORD = EnvLoader.get("DB_PASS");

    /**
     * Starts the shell: connects, then reads and runs one command per line until
     * quit, exit, or end-of-input (Ctrl-D).
     * @param args unused
     */
    public static void main(String[] args) {
        System.out.println("Welcome to the Gradebook Manager! Type 'help' for commands.");

        Session session = new Session();
        CommandProcessor processor = new CommandProcessor(session);

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             Scanner lineScan = new Scanner(System.in)) {

            while (!session.isExit()) {
                System.out.print(session.prompt());
                System.out.flush();
                if (!lineScan.hasNextLine()) {
                    System.out.println();
                    break;
                }
                String[] fullCommand = CommandProcessor.parseCommand(lineScan.nextLine());
                if (fullCommand.length == 0) {
                    continue;
                }
                try {
                    processor.executeCommand(conn, fullCommand);
                } catch (SQLException e) {
                    System.out.println("error: " + DbErrors.describe(e));
                } catch (RuntimeException e) {
                    System.out.println("error: unexpected problem running that command (" + e.getMessage() + ")");
                }
            }
        } catch (SQLException e) {
            System.out.println("error: could not connect to the database: " + e.getMessage());
            System.exit(1);
        }
    }
}
