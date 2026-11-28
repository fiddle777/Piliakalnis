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
        try {
            if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            System.out.println("\n\n\n\n\n\n\n\n\n\n");
        }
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
        int oldGold = piliakalnis.getGold();
        int oldMorale = piliakalnis.getMorale();
        int oldFood = piliakalnis.getFood();
        int oldPopulation = piliakalnis.getPopulation();
        int oldDefense = piliakalnis.getDefense();
        int oldFaith = piliakalnis.getFaith();

        ActionResult actionResult = action.execute(piliakalnis);
        List<EventResult> eventResults = eventManager.rollEvents(piliakalnis);
        TurnOutcome outcome = buildTurnOutcome(actionResult, eventResults);

        cls();
        showTurnSummary(outcome.story, oldGold, oldMorale, oldFood,
                oldPopulation, oldDefense, oldFaith);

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
    private void showTurnSummary(String story, int oldGold, int oldMorale, int oldFood,
                                 int oldPopulation, int oldDefense, int oldFaith) {
        ui.printTurnHeader(piliakalnis);
        ui.printResourceDiffs(piliakalnis, oldGold, oldMorale, oldFood,
                oldPopulation, oldDefense, oldFaith);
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