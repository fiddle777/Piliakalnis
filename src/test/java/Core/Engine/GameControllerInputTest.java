package Core.Engine;

import Core.Piliakalnis;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Characterization tests: lock in how GameController currently handles user input,
 * driven through the public startGame() loop with scripted console input.
 * No turn is processed in these scenarios, so random events and System.exit are never reached.
 */
@Timeout(10)
class GameControllerInputTest {

    private static final String ENTER = "\n";
    private static final String TERMINATED = "YOU HAVE BEEN TERMINATED.";
    private static final String NOT_A_NUMBER = "IVESK SKAICIU";
    private static final String OUT_OF_RANGE = "NETEISINGAS PASIRINKIMAS, VALDOVE!";
    private static final String NOT_AVAILABLE = "NEGALIME ATLIKTI SIO VEIKSMO, VALDOVE!";
    private static final String PROMPT = "Ka norite daryti?";
    private static final int BUILD_FORT_CHOICE = 6;

    private InputStream originalIn;
    private PrintStream originalOut;

    @BeforeEach
    void saveConsole() {
        originalIn = System.in;
        originalOut = System.out;
    }

    @AfterEach
    void restoreConsole() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    /** Runs a full game with the given input lines (intro ENTER is added) and returns console output. */
    private String play(Piliakalnis p, String... lines) {
        StringBuilder input = new StringBuilder(ENTER);
        for (String line : lines) {
            input.append(line).append(ENTER);
        }
        System.setIn(new ByteArrayInputStream(input.toString().getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));

        new GameController(p).startGame();

        System.setOut(originalOut);
        return out.toString(StandardCharsets.UTF_8);
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) {
            n++;
        }
        return n;
    }

    private static void assertStateUnchanged(Piliakalnis expected, Piliakalnis actual) {
        assertEquals(expected.getYear(), actual.getYear(), "year");
        assertEquals(expected.getYearsOfRule(), actual.getYearsOfRule(), "years of rule");
        assertEquals(expected.getGold(), actual.getGold(), "gold");
        assertEquals(expected.getFood(), actual.getFood(), "food");
        assertEquals(expected.getMorale(), actual.getMorale(), "morale");
        assertEquals(expected.getPopulation(), actual.getPopulation(), "population");
        assertEquals(expected.getDefense(), actual.getDefense(), "defense");
        assertEquals(expected.getFaith(), actual.getFaith(), "faith");
        assertEquals(expected.getFortLevel(), actual.getFortLevel(), "fort level");
    }

    @Test
    void zeroEndsGameImmediately() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();

        String out = play(p, "0");

        assertEquals(1, count(out, PROMPT), "one menu prompt before exit");
        assertEquals(1, count(out, TERMINATED));
        assertStateUnchanged(Piliakalnis.createInitPiliakalnis(), p);
    }

    @Test
    void introIsShownBeforeFirstMenu() {
        String out = play(Piliakalnis.createInitPiliakalnis(), "0");

        assertTrue(out.indexOf("Esate nedidelio baltu piliakalnio vadas.") < out.indexOf(PROMPT));
        assertTrue(out.contains("Spauskite ENTER, kad testi..."));
    }

    @Test
    void textInputAsksForNumberAndShowsMenuAgain() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();

        String out = play(p, "abc", "0");

        assertEquals(1, count(out, NOT_A_NUMBER));
        assertEquals(2, count(out, PROMPT), "menu is shown again after invalid input");
        assertEquals(1, count(out, TERMINATED));
        assertStateUnchanged(Piliakalnis.createInitPiliakalnis(), p);
    }

    @Test
    void emptyAndPaddedInputAreNotNumbers() {
        // Current behaviour: input is not trimmed, so " 1" and "0 " are rejected as non-numbers.
        String out = play(Piliakalnis.createInitPiliakalnis(), "", " 1", "0 ", "0");

        assertEquals(3, count(out, NOT_A_NUMBER));
        assertEquals(1, count(out, TERMINATED));
    }

    @Test
    void numbersOutsideActionRangeAreRejected() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();

        // 9 actions exist: 10 is the first value above the range, -1 is below it
        String out = play(p, "10", "-1", "99", "0");

        assertEquals(3, count(out, OUT_OF_RANGE));
        assertFalse(out.contains(NOT_A_NUMBER));
        assertStateUnchanged(Piliakalnis.createInitPiliakalnis(), p);
    }

    @Test
    void unavailableActionIsRejectedWithoutProcessingTurn() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();
        p.setGold(0); // BuildFort needs gold
        Piliakalnis expected = Piliakalnis.createInitPiliakalnis();
        expected.setGold(0);

        String out = play(p, String.valueOf(BUILD_FORT_CHOICE), "0");

        assertEquals(1, count(out, NOT_AVAILABLE));
        assertFalse(out.contains("POKYCIAI:"), "no turn summary is shown");
        assertStateUnchanged(expected, p);
    }

    @Test
    void severalInvalidInputsInOneGame() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();
        p.setGold(0);

        String out = play(p, "x", "42", String.valueOf(BUILD_FORT_CHOICE), "0");

        assertEquals(1, count(out, NOT_A_NUMBER));
        assertEquals(1, count(out, OUT_OF_RANGE));
        assertEquals(1, count(out, NOT_AVAILABLE));
        assertEquals(4, count(out, PROMPT));
        assertEquals(1, count(out, TERMINATED));
    }
}
