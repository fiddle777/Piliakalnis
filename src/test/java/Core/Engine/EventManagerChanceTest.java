package Core.Engine;

import Core.Piliakalnis;
import Core.Results.EventResult;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventManagerChanceTest {
    private record Event(String getEventText, int getChancePercent) implements GameEvent {
        public boolean canTrigger(Piliakalnis state) { return true; }
        public EventResult execute(Piliakalnis state) { return new EventResult(getEventText); }
    }

    private static final class Draws extends Random {
        private final int[] values;
        private int count;

        Draws(int... values) { this.values = values; }

        @Override
        public int nextInt(int bound) {
            int value = values[count++];
            if (value < 0 || value >= bound) {
                throw new AssertionError("Unexpected draw " + value + " for bound " + bound);
            }
            return value;
        }
    }

    private List<String> roll(List<GameEvent> events, int... draws) {
        Draws random = new Draws(draws);
        EventManager manager = new EventManager(events, random);
        List<EventResult> results = manager.rollEvents(Piliakalnis.createInitPiliakalnis());
        assertEquals(draws.length, random.count);
        return results.stream().map(EventResult::getStoryText).toList();
    }

    @Test
    void rollEqualToChanceQualifies() {
        assertEquals(List.of("raid"), roll(List.of(new Event("raid", 30)), 29, 0));
    }

    @Test
    void rollOneAboveChanceFails() {
        assertEquals(List.of(), roll(List.of(new Event("raid", 30)), 30));
    }

    @Test
    void extremeChancesSkipProbabilityDrawAndKeepCandidateOrder() {
        List<GameEvent> events = List.of(new Event("negative", -1), new Event("zero", 0),
                new Event("first", 100), new Event("second", 101));
        assertEquals(List.of("second"), roll(events, 1));
    }

    @Test
    void emptyCatalogUsesNoDraws() {
        assertEquals(List.of(), roll(List.of()));
    }
}
