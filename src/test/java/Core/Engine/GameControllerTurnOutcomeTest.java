package Core.Engine;

import Core.Piliakalnis;
import Core.Results.ActionResult;
import Core.Results.EventResult;
import Core.UI.ConsoleUI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Characterization tests for GameController.buildTurnOutcome().
 * Cases 1-12 follow 1 ND table 5; the remaining cases lock in behaviour that table did not cover.
 */
class GameControllerTurnOutcomeTest {

    private static final String SEPARATOR = "\n\n";

    private GameController controller;

    @BeforeEach
    void createController() {
        controller = new GameController(Piliakalnis.createInitPiliakalnis(),
                new ByteArrayInputStream(new byte[0]), new EventManager(), new ConsoleUI(), code -> { });
    }

    private static EventResult event(String text) {
        return new EventResult(text);
    }

    private static EventResult gameOver(String text) {
        return new EventResult(text, true);
    }

    private GameController.TurnOutcome build(ActionResult action, EventResult... events) {
        return controller.buildTurnOutcome(action, new ArrayList<>(List.of(events)));
    }

    private static void assertNoGameOver(GameController.TurnOutcome outcome) {
        assertFalse(outcome.gameOver);
        assertNull(outcome.gameOverMessage);
    }

    // ---- 1 ND table 5 ----

    @Test
    void case01_nullActionAndNullEvents() {
        GameController.TurnOutcome outcome = controller.buildTurnOutcome(null, null);

        assertEquals("", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case02_actionTextNullAndNoEvents() {
        GameController.TurnOutcome outcome = build(new ActionResult(null));

        assertEquals("", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case03_actionTextEmptyAndNoEvents() {
        GameController.TurnOutcome outcome = build(new ActionResult(""));

        assertEquals("", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case04_actionTextOnly() {
        GameController.TurnOutcome outcome = build(new ActionResult("Veiksmas"));

        assertEquals("Veiksmas", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case05_singleEventHasNoLeadingSeparator() {
        GameController.TurnOutcome outcome = build(null, event("Ivykis"));

        assertEquals("Ivykis", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case06_actionThenEventSeparatedByBlankLine() {
        GameController.TurnOutcome outcome = build(new ActionResult("Veiksmas"), event("Ivykis"));

        assertEquals("Veiksmas" + SEPARATOR + "Ivykis", outcome.story);
    }

    @Test
    void case07_twoEventsKeepOrder() {
        GameController.TurnOutcome outcome = build(null, event("Pirmas"), event("Antras"));

        assertEquals("Pirmas" + SEPARATOR + "Antras", outcome.story);
    }

    @Test
    void case08_eventWithNullTextIsSkipped() {
        GameController.TurnOutcome outcome = build(null, event(null));

        assertEquals("", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case09_eventWithEmptyTextIsSkipped() {
        GameController.TurnOutcome outcome = build(null, event(""));

        assertEquals("", outcome.story);
        assertNoGameOver(outcome);
    }

    @Test
    void case10_gameOverWithNullText() {
        GameController.TurnOutcome outcome = build(null, gameOver(null));

        assertTrue(outcome.gameOver);
        assertNull(outcome.gameOverMessage);
        assertEquals("", outcome.story);
    }

    @Test
    void case11_gameOverWithEmptyText() {
        GameController.TurnOutcome outcome = build(null, gameOver(""));

        assertTrue(outcome.gameOver);
        assertNull(outcome.gameOverMessage);
        assertEquals("", outcome.story);
    }

    @Test
    void case12_gameOverTextBecomesMessageNotStory() {
        GameController.TurnOutcome outcome = build(null, gameOver("Pabaiga"));

        assertTrue(outcome.gameOver);
        assertEquals("Pabaiga", outcome.gameOverMessage);
        assertEquals("", outcome.story);
    }

    // ---- beyond 1 ND table 5 ----

    @Test
    void emptyEventsBetweenTextsDoNotAddExtraSeparators() {
        GameController.TurnOutcome outcome = build(new ActionResult("Veiksmas"),
                event(""), event("Ivykis"), event(null));

        assertEquals("Veiksmas" + SEPARATOR + "Ivykis", outcome.story);
    }

    @Test
    void gameOverAmongNormalEventsKeepsTheirStory() {
        GameController.TurnOutcome outcome = build(new ActionResult("Veiksmas"),
                event("Pirmas"), gameOver("Pabaiga"), event("Antras"));

        assertEquals("Veiksmas" + SEPARATOR + "Pirmas" + SEPARATOR + "Antras", outcome.story);
        assertTrue(outcome.gameOver);
        assertEquals("Pabaiga", outcome.gameOverMessage);
    }

    @Test
    void lastNonEmptyGameOverMessageWins() {
        GameController.TurnOutcome outcome = build(null, gameOver("Pirma pabaiga"), gameOver("Antra pabaiga"));

        assertEquals("Antra pabaiga", outcome.gameOverMessage);
    }

    @Test
    void laterGameOverWithoutTextKeepsEarlierMessage() {
        GameController.TurnOutcome outcome = build(null, gameOver("Pabaiga"), gameOver(null), gameOver(""));

        assertTrue(outcome.gameOver);
        assertEquals("Pabaiga", outcome.gameOverMessage);
    }
}
