package Core.Engine;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Locale;

/** Clears the console screen: Windows through cmd.exe, other systems through an ANSI escape sequence. */
final class ConsoleScreen {
    static final String ANSI_CLEAR = "\033[H\033[2J";
    static final String FALLBACK = "\n\n\n\n\n\n\n\n\n\n";
    private static final String DEFAULT_SYSTEM_ROOT = "C:\\Windows";

    private ConsoleScreen() {
    }

    static void clear() {
        clear(System.getProperty("os.name"), System.out);
    }

    static void clear(String osName, PrintStream out) {
        if (isWindows(osName)) {
            clearWindows(out);
        } else {
            out.print(ANSI_CLEAR);
            out.flush();
        }
    }

    static boolean isWindows(String osName) {
        return osName != null && osName.toLowerCase(Locale.ROOT).contains("windows");
    }

    static String windowsShell() {
        String systemRoot = System.getenv().getOrDefault("SystemRoot", DEFAULT_SYSTEM_ROOT);
        return Path.of(systemRoot, "System32", "cmd.exe").toString();
    }

    private static void clearWindows(PrintStream out) {
        try {
            new ProcessBuilder(windowsShell(), "/c", "cls").inheritIO().start().waitFor();
        } catch (IOException e) {
            out.println(FALLBACK);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            out.println(FALLBACK);
        }
    }
}
