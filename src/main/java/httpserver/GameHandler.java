package httpserver;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GameHandler implements Handler {

    private static final String GUESS_FORM = """
            <form method="post" action="/game">
            <input type="number" name="guess" min="1" max="100" required>
            <button type="submit">Guess</button>
            </form>
            """;

    private final SessionManager sessionManager;
    private final NumberGenerator numberGenerator;

    public GameHandler(SessionManager sessionManager, NumberGenerator numberGenerator) {
        this.sessionManager = sessionManager;
        this.numberGenerator = numberGenerator;
    }

    @Override
    public Response handle(Request request) {
        var sessionId = resolveSessionId(request);
        if (request.method().equals("POST")) {
            return handlePost(request, sessionId);
        }
        var gameState = (GameState) sessionManager.getSession(sessionId).get().get("game");
        return buildResponse(sessionId, getGamePage(gameState).getBytes());
    }

    private String resolveSessionId(Request request) {
        var cookieSessionId = request.cookies().get("session_id");
        if (cookieSessionId != null && sessionManager.getSession(cookieSessionId).isPresent()) {
            return cookieSessionId;
        }
        return createNewSession();
    }

    private String createNewSession() {
        var sessionId = sessionManager.createSession();
        var secretNumber = numberGenerator.generate();
        var gameState = new GameState(secretNumber, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", gameState);
        return sessionId;
    }

    private String feedbackMessage(int guess, int secretNumber) {
        if (guess == secretNumber) {
            return "Correct!";
        }
        if (guess < secretNumber) {
            return "Too low!";
        }
        return "Too high!";
    }

    private String wrapHtml(String content) {
        return "<html><body>\n" + content + "</body></html>\n";
    }

    private String playAgainForm() {
        return "<form method=\"post\" action=\"/game\">\n<button type=\"submit\">Play Again</button>\n</form>\n";
    }

    private String gameOverPage(GameState gameState) {
        var lastGuess = gameState.guesses().getLast();
        if (lastGuess == gameState.secretNumber()) {
            return wrapHtml("<p>Correct!</p>\n" + playAgainForm());
        }
        return wrapHtml("<p>Game over! The number was " + gameState.secretNumber() + "</p>\n" + playAgainForm());
    }

    private String getGamePage(GameState gameState) {
        if (gameState.gameOver()) {
            return gameOverPage(gameState);
        }
        var instructions = "<p>Guess a number between 1 and 100</p>\n";
        if (gameState.guesses().isEmpty()) {
            return wrapHtml(instructions + GUESS_FORM);
        }
        var guessesRemaining = 7 - gameState.guesses().size();
        var guessHistory = gameState.guesses().stream()
                .map(guess -> "<p>" + guess + ": " + feedbackMessage(guess, gameState.secretNumber()) + "</p>\n")
                .collect(Collectors.joining());
        return wrapHtml(instructions + "<p>Guesses remaining: " + guessesRemaining + "</p>\n" + guessHistory + GUESS_FORM);
    }

    private Response buildResponse(String sessionId, byte[] body) {
        return new Response(200, Map.of("Content-Type", "text/html"), Map.of("session_id", sessionId), body);
    }

    private Response handlePost(Request request, String sessionId) {
        var bodyString = new String(request.body());
        if (!bodyString.contains("=")) {
            var session = sessionManager.getSession(sessionId).get();
            session.put("game", new GameState(numberGenerator.generate(), List.of(), false));
            return new Response(302, Map.of("Location", "/game"), Map.of("session_id", sessionId), new byte[0]);
        }
        var parts = bodyString.split("=");
        var guess = Integer.parseInt(parts[1]);
        var session = sessionManager.getSession(sessionId).get();
        var gameState = (GameState) session.get("game");
        var updatedGuesses = Stream.concat(gameState.guesses().stream(), Stream.of(guess)).toList();
        var isSeventhWrongGuess = updatedGuesses.size() >= 7 && guess != gameState.secretNumber();
        var gameOver = isSeventhWrongGuess || guess == gameState.secretNumber();
        var updatedGameState = new GameState(gameState.secretNumber(), updatedGuesses, gameOver);
        session.put("game", updatedGameState);
        return new Response(302, Map.of("Location", "/game"), Map.of("session_id", sessionId), new byte[0]);
    }
}
