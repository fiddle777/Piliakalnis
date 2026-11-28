package Core.Engine;

import Actions.Action.*;
import Actions.Build.BuildAltar;
import Actions.Build.BuildFarmstead;
import Actions.Build.BuildFort;
import Actions.Build.BuildMarket;
import Core.*;
import Core.Results.ActionResult;
import Core.Results.EventResult;
import Core.UI.ConsoleUI;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

public class GameController {
    private static final String STORY_SEPARATOR = "\n\n";

    private final Piliakalnis piliakalnis;
    private final Scanner scanner;
    private final List<GameAction> allActions;
    private final EventManager eventManager;
    private final ConsoleUI ui;

    private enum TurnState { CONTINUE, QUIT, GAME_OVER }

    public GameController(Piliakalnis piliakalnis) {
        this(piliakalnis, System.in, new EventManager(), new ConsoleUI());
    }

    public GameController(Piliakalnis piliakalnis, InputStream input, EventManager eventManager, ConsoleUI ui) {
        this.piliakalnis = piliakalnis;
        this.scanner = new Scanner(input, StandardCharsets.UTF_8);
        this.eventManager = eventManager;
        this.ui = ui;
        this.allActions = new ActionFactory().createDefaultActions();
    }

    public void startGame() {
        ui.showIntro();
        waitForEnter();
        TurnState state = TurnState.CONTINUE;
        while (state == TurnState.CONTINUE) {
            cls();
            ui.showMainMenu(piliakalnis);
            ui.showActionsMenu(allActions, piliakalnis);
            state = handleUserInput();
        }
        if (state == TurnState.QUIT) {
            cls();
            System.out.println("YOU HAVE BEEN TERMINATED.");
        }
    }
    public static void cls() {
        ConsoleScreen.clear();
    }
    private TurnState handleUserInput() {
        System.out.println("\tKa norite daryti?");
        String input = scanner.nextLine();
        if ("0".equals(input)) {
            return TurnState.QUIT;
        }
        int choice;
        try {
            choice = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("IVESK SKAICIU");
            return TurnState.CONTINUE;
        }
        if (choice < 1 || choice > allActions.size()) {
            System.out.println("NETEISINGAS PASIRINKIMAS, VALDOVE!");
            return TurnState.CONTINUE;
        }
        GameAction action = allActions.get(choice - 1);
        if (!action.isAvailable(piliakalnis)) {
            System.out.println("NEGALIME ATLIKTI SIO VEIKSMO, VALDOVE!");
            return TurnState.CONTINUE;
        }
        return processTurn(action);
    }
    private TurnState processTurn(GameAction action) {
        ResourceSnapshot before = ResourceSnapshot.of(piliakalnis);

        ActionResult actionResult = action.execute(piliakalnis);
        List<EventResult> eventResults = eventManager.rollEvents(piliakalnis);
        TurnOutcome outcome = buildTurnOutcome(actionResult, eventResults);

        cls();
        showTurnSummary(outcome.story, before);

        if (outcome.gameOver) {
            ui.showGameOverScreen(piliakalnis, outcome.gameOverMessage);
            waitForEnter();
            return TurnState.GAME_OVER;
        }
        return TurnState.CONTINUE;
    }
    TurnOutcome buildTurnOutcome(ActionResult actionResult, List<EventResult> eventResults) {
        List<EventResult> events = eventResults == null ? List.of() : eventResults;
        StringBuilder story = new StringBuilder();
        if (actionResult != null) {
            appendStory(story, actionResult.storyText);
        }
        boolean gameOver = false;
        String gameOverMessage = null;
        for (EventResult event : events) {
            if (event.isGameOver()) {
                gameOver = true;
                gameOverMessage = latestMessage(gameOverMessage, event.getStoryText());
            } else {
                appendStory(story, event.getStoryText());
            }
        }
        return new TurnOutcome(story.toString(), gameOver, gameOverMessage);
    }
    private static void appendStory(StringBuilder story, String text) {
        if (!hasText(text)) {
            return;
        }
        if (!story.isEmpty()) {
            story.append(STORY_SEPARATOR);
        }
        story.append(text);
    }
    private static String latestMessage(String current, String candidate) {
        return hasText(candidate) ? candidate : current;
    }
    private static boolean hasText(String text) {
        return text != null && !text.isEmpty();
    }
    private void showTurnSummary(String story, ResourceSnapshot before) {
        ui.printTurnHeader(piliakalnis);
        // ConsoleUI still takes the six values separately
        ui.printResourceDiffs(piliakalnis, before.gold(), before.morale(), before.food(),
                before.population(), before.defense(), before.faith());
        ui.printStoryBlock(story);
        waitForEnter();
    }
    private void waitForEnter() {
        System.out.println("Spauskite ENTER, kad testi...");
        scanner.nextLine();
    }
    static class TurnOutcome {
        final String story;
        final boolean gameOver;
        final String gameOverMessage;

        private TurnOutcome(String story, boolean gameOver, String gameOverMessage) {
            this.story = story;
            this.gameOver = gameOver;
            this.gameOverMessage = gameOverMessage;
        }
    }
}