package Core.Engine;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleScreenTest {

    @Test
    void recognisesWindowsNames() {
        assertTrue(ConsoleScreen.isWindows("Windows 11"));
        assertTrue(ConsoleScreen.isWindows("Windows Server 2022"));
        assertFalse(ConsoleScreen.isWindows("Linux"));
        assertFalse(ConsoleScreen.isWindows("Mac OS X"));
        assertFalse(ConsoleScreen.isWindows(null));
    }

    @Test
    void windowsCheckDoesNotDependOnDefaultLocale() {
        Locale original = Locale.getDefault();
        try {
            // In Turkish, "I".toLowerCase() is a dotless i, so "WINDOWS" would not contain "windows"
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertTrue(ConsoleScreen.isWindows("WINDOWS"));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void nonWindowsSystemsGetAnsiClearSequence() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        ConsoleScreen.clear("Linux", out);

        assertEquals(ConsoleScreen.ANSI_CLEAR, bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void windowsShellIsCmdInSystem32() {
        Path shell = Path.of(ConsoleScreen.windowsShell());

        assertTrue(shell.endsWith(Path.of("System32", "cmd.exe")), shell.toString());
    }
}
