import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Properties;

/** Loads database settings from config.properties, falling back to environment variables. */
public class EnvLoader {
    private static final Properties props = new Properties();

    /**
     * Loads key=value settings from a properties file. A missing file is not fatal, since the
     * settings can also come from environment variables.
     * @param filePath path of the properties file
     */
    public static void loadEnv(String filePath) {
        try (Reader reader = new FileReader(filePath)) {
            props.load(reader);
        } catch (IOException e) {
            System.err.println("note: could not load " + filePath + " (" + e.getMessage() + "); using environment variables");
        }
    }

    /**
     * Returns a setting from the properties file, or from the environment variable of the same
     * name if the file does not have it.
     * @param key the setting name, e.g. DB_URL
     * @return the value, or null if neither source has it
     */
    public static String get(String key) {
        String value = props.getProperty(key);
        return value != null ? value : System.getenv(key);
    }
}
