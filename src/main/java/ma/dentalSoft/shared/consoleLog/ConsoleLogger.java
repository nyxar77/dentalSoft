package ma.dentalSoft.shared.consoleLog;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Affiche des messages horodatés et colorés (ANSI) dans la console.
 */
public final class ConsoleLogger {

    private ConsoleLogger() {}

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GREEN = "\u001B[32m";
    private static final String CYAN = "\u001B[36m";
    private static final String GRAY = "\u001B[90m";

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static volatile boolean colorsEnabled = true;

    public static void setColorsEnabled(boolean enabled) {
        colorsEnabled = enabled;
    }

    public static void info(String message) {
        print("INFO ", GREEN, message, false);
    }

    public static void warn(String message) {
        print("WARN ", YELLOW, message, false);
    }

    public static void error(String message) {
        print("ERROR", RED, message, true);
    }

    public static void error(String message, String exceptionMsg) {
        print("ERROR", RED, message + " => " + exceptionMsg, true);
    }

    public static void error(String message, Throwable t) {
        if (t != null) {
            error(message, t.getMessage());
        } else {
            error(message);
        }
    }

    public static void log(String message) {
        print("LOG  ", CYAN, message, false);
    }

    public static void debug(String message) {
        print("DEBUG", CYAN, message, false);
    }

    private static void print(String level, String color, String message, boolean useErrStream) {
        String ts = LocalDateTime.now().format(TS);
        String prefix = format(GRAY, "[" + ts + "] ")
                + format(color, "[" + level + "] ")
                + RESET;
        String line = prefix + (message == null ? "null" : message);

        if (useErrStream) {
            System.err.println(line);
        } else {
            System.out.println(line);
        }
    }

    private static String format(String color, String text) {
        if (!colorsEnabled) {
            return text;
        }
        return color + text + RESET;
    }
}
