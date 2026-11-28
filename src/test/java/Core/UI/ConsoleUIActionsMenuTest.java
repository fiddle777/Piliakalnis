package Core.UI;

import Core.Engine.GameAction;
import Core.Piliakalnis;
import Core.Results.ActionResult;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ResourceLock(Resources.SYSTEM_OUT)
class ConsoleUIActionsMenuTest {
    private static final String NL = System.lineSeparator();
    private static final String HEADER = "GALIMI VEIKSMAI:" + NL + "-".repeat(50) + NL;
    private static final String EXIT = "0) Baigti zaidima" + NL;

    @Test
    void emptyMenuStillShowsExit() {
        assertEquals(HEADER + EXIT, render(List.of()));
    }

    @Test
    void listsActionsInOrderWithAvailabilityAndOptionalDetails() {
        List<GameAction> actions = List.of(
                new MenuAction("A", true, "5", "X"),
                new MenuAction("B", false, "2", ""),
                new MenuAction("C", true, null, "Y"),
                new MenuAction("D", true, "", null));

        String expected = HEADER
                + " 1) A" + " ".repeat(28) + "[I / II]" + NL
                + "    K: 5" + " ".repeat(27) + "| R: X" + NL + NL
                + " 2) B" + " ".repeat(28) + "[I / II] (NEGALIMA)" + NL
                + "    K: 2" + " ".repeat(26) + NL + NL
                + " 3) C" + " ".repeat(28) + "[I / II]" + NL
                + "    R: Y" + " ".repeat(26) + NL + NL
                + " 4) D" + " ".repeat(28) + "[I / II]" + NL + NL + EXIT;
        assertEquals(expected, render(actions));
    }

    private String render(List<GameAction> actions) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            new ConsoleUI().showActionsMenu(actions, Piliakalnis.createInitPiliakalnis());
        } finally {
            System.setOut(original);
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    private record MenuAction(String getName, boolean available, String getCostDescription,
                              String getRequirementDescription) implements GameAction {
        public String getCategory1() { return "I"; }
        public String getCategory2() { return "II"; }
        public boolean isAvailable(Piliakalnis state) { return available; }
        public ActionResult execute(Piliakalnis state) {
            throw new AssertionError("Displaying the menu must not execute an action");
        }
    }
}
