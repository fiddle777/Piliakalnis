package Core.Engine;

import Actions.Action.Hunt;
import Core.Piliakalnis;
import Core.Results.EventResult;
import Core.UI.ConsoleUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Characterization tests for a full turn: action, events, turn summary and game over.
 * Events come from a fixed fake. After game over, startGame() returns without the quit message.
 */
@Timeout(10)
class GameControllerTurnTest {

    private static final String ENTER = "\n";
    private static final String HUNT = "1";
    private static final String QUIT = "0";
    private static final String PROMPT = "Ka norite daryti?";
    private static final String TERMINATED = "YOU HAVE BEEN TERMINATED.";

    /** EventManager that returns prepared results instead of rolling random events. */
    private static class FixedEvents extends EventManager {
        private final List<EventResult> results;
        final List<Piliakalnis> calls = new ArrayList<>();

        FixedEvents(EventResult... results) {
            this.results = List.of(results);
        }

        @Override
        public List<EventResult> rollEvents(Piliakalnis p) {
            calls.add(p);
            return results;
        }
    }

    /** EventManager that changes several resources, so every line of the turn summary differs. */
    private static class ResourceChangingEvents extends EventManager {
        @Override
        public List<EventResult> rollEvents(Piliakalnis p) {
            p.setGold(p.getGold() - 7);
            p.setPopulation(p.getPopulation() - 2);
            p.setDefense(p.getDefense() + 3);
            p.setFaith(p.getFaith() + 1);
            return List.of();
        }
    }

    private PrintStream originalOut;

    @BeforeEach
    void saveConsole() {
        originalOut = System.out;
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(originalOut);
    }

    private String play(Piliakalnis p, EventManager events, String... lines) {
        StringBuilder input = new StringBuilder(ENTER);
        for (String line : lines) {
            input.append(line).append(ENTER);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));

        new GameController(p,
                new ByteArrayInputStream(input.toString().getBytes(StandardCharsets.UTF_8)),
                events, new ConsoleUI()).startGame();

        System.setOut(originalOut);
        return out.toString(StandardCharsets.UTF_8);
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    private static Piliakalnis afterHunt() {
        Piliakalnis expected = Piliakalnis.createInitPiliakalnis();
        new Hunt().execute(expected);
        return expected;
    }

    @Test
    void validActionChangesStateAndShowsSummary() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();
        int oldFood = p.getFood();
        Piliakalnis expected = afterHunt();

        // HUNT, ENTER after summary, QUIT
        String out = play(p, new FixedEvents(), HUNT, "", QUIT);

        assertEquals(expected.getFood(), p.getFood());
        assertEquals(expected.getMorale(), p.getMorale());
        assertEquals(expected.getGold(), p.getGold());
        assertTrue(out.contains("POKYCIAI:"));
        assertTrue(out.contains(String.format("Maistas:    %4d -> %4d (%+d)", oldFood, p.getFood(), p.getFood() - oldFood)));
        assertTrue(out.contains("Medziotojai iszigiuoja"), "action story is shown");
        assertEquals(2, count(out, PROMPT), "menu is shown again after the turn");
        assertEquals(1, count(out, TERMINATED));
    }

    @Test
    void eventsAreRolledOnceAfterActionWithSameState() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();
        FixedEvents events = new FixedEvents();

        play(p, events, HUNT, "", QUIT);

        assertEquals(1, events.calls.size());
        assertSame(p, events.calls.get(0));
    }

    @Test
    void eventStoryFollowsActionStory() {
        String out = play(Piliakalnis.createInitPiliakalnis(), new FixedEvents(new EventResult("Testinis ivykis")),
                HUNT, "", QUIT);

        assertTrue(out.contains("NAUJIENOS:"));
        assertTrue(out.indexOf("Medziotojai iszigiuoja") < out.indexOf("Testinis ivykis"));
        assertEquals(1, count(out, TERMINATED));
    }

    @Test
    void twoTurnsInOneGame() {
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();
        Piliakalnis expected = afterHunt();
        new Hunt().execute(expected);
        FixedEvents events = new FixedEvents();

        String out = play(p, events, HUNT, "", HUNT, "", QUIT);

        assertEquals(2, events.calls.size());
        assertEquals(expected.getFood(), p.getFood());
        assertEquals(2, out.split("POKYCIAI:", -1).length - 1);
    }

    @Test
    void gameOverShowsMessageAndEndsGame() {
        // HUNT, ENTER after summary, ENTER after game over screen; the game ends without asking again
        String out = play(Piliakalnis.createInitPiliakalnis(), new FixedEvents(new EventResult("Testine pabaiga", true)),
                HUNT, "", "");

        assertEquals(1, count(out, PROMPT), "no menu after game over");
        assertEquals(0, count(out, TERMINATED), "quit message is only for the player's own exit");
        assertTrue(out.contains("ZAIDIMO PABAIGA"));
        assertTrue(out.contains("Testine pabaiga"));
        assertTrue(out.indexOf("POKYCIAI:") < out.indexOf("ZAIDIMO PABAIGA"), "summary is shown before game over");
    }

    @Test
    void gameOverWithoutMessageShowsDefaultText() {
        String out = play(Piliakalnis.createInitPiliakalnis(), new FixedEvents(new EventResult(null, true)),
                HUNT, "", "");

        assertEquals(1, count(out, PROMPT));
        assertTrue(out.contains("Jusu valdzia baige savo egzistavima."));
    }

    @Test
    void gameOverTextIsNotPartOfTurnStory() {
        String out = play(Piliakalnis.createInitPiliakalnis(), new FixedEvents(new EventResult("Testine pabaiga", true)),
                HUNT, "", "");

        int news = out.indexOf("NAUJIENOS:");
        int end = out.indexOf("ZAIDIMO PABAIGA");
        assertFalse(out.substring(news, end).contains("Testine pabaiga"));
    }

    @Test
    void summaryShowsEveryResourceWithItsOwnOldValue() {
        Piliakalnis start = Piliakalnis.createInitPiliakalnis();
        Piliakalnis p = Piliakalnis.createInitPiliakalnis();

        String out = play(p, new ResourceChangingEvents(), HUNT, "", QUIT);

        // start values all differ (300, 180, 20, 4, 40, 40), so a swapped old value would show up here
        assertTrue(out.contains(diff("Auksas:     ", start.getGold(), p.getGold())), out);
        assertTrue(out.contains(diff("Maistas:    ", start.getFood(), p.getFood())), out);
        assertTrue(out.contains(diff("Gynyba:     ", start.getDefense(), p.getDefense())), out);
        assertTrue(out.contains(diff("Tikejimas:  ", start.getFaith(), p.getFaith())), out);
        assertTrue(out.contains(diff("Morale:     ", start.getMorale(), p.getMorale())), out);
        assertTrue(out.contains(diff("Zmones:     ", start.getPopulation(), p.getPopulation())), out);
    }

    private static String diff(String label, int before, int after) {
        return String.format(label + "%4d -> %4d (%+d)", before, after, after - before);
    }
}
