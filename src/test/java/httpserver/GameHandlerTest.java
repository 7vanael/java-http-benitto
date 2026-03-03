package httpserver;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class GameHandlerTest {

    @Test
    void existingSessionReusedWhenValidSessionIdCookiePresent() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 99;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var existingSessionId = sessionManager.createSession();
        var existingGameState = new GameState(7, List.of(3, 5), false);
        sessionManager.getSession(existingSessionId).get().put("game", existingGameState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", existingSessionId), new byte[0]);

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(200);
        var returnedSessionId = response.cookies().get("session_id");
        assertThat(returnedSessionId).isEqualTo(existingSessionId);

        var session = sessionManager.getSession(existingSessionId);
        assertThat(session).isPresent();
        var gameState = (GameState) session.get().get("game");
        assertThat(gameState.secretNumber()).isEqualTo(7);
        assertThat(gameState.guesses()).containsExactly(3, 5);
    }

    @Test
    void postWithCorrectGuessReturns302RedirectToGameAndGameOverTrue() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=50".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
        var updatedGameState = (GameState) sessionManager.getSession(sessionId).get().get("game");
        assertThat(updatedGameState.gameOver()).isTrue();
    }

    @Test
    void postWithGuessTooLowReturns302RedirectToGameAndGameOverFalse() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=30".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
        var updatedGameState = (GameState) sessionManager.getSession(sessionId).get().get("game");
        assertThat(updatedGameState.gameOver()).isFalse();
    }

    @Test
    void postWithGuessTooHighReturns302RedirectToGameAndGameOverFalse() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=70".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
        var updatedGameState = (GameState) sessionManager.getSession(sessionId).get().get("game");
        assertThat(updatedGameState.gameOver()).isFalse();
    }

    @Test
    void seventhWrongGuessReturns302RedirectToGameAndSetsGameOverTrue() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(1, 2, 3, 4, 5, 6), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=7".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
        var updatedGameState = (GameState) sessionManager.getSession(sessionId).get().get("game");
        assertThat(updatedGameState.gameOver()).isTrue();
    }

    @Test
    void postWithNoGuessBodyResetsGameStateWhileKeepingSameSessionId() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 99;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var existingSessionId = sessionManager.createSession();
        var gameOverState = new GameState(50, List.of(1, 2, 3, 4, 5, 6, 7), true);
        sessionManager.getSession(existingSessionId).get().put("game", gameOverState);

        var request = new Request("POST", "/game", Map.of(), Map.of("session_id", existingSessionId), new byte[0]);

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.cookies().get("session_id")).isEqualTo(existingSessionId);

        var resetGameState = (GameState) sessionManager.getSession(existingSessionId).get().get("game");
        assertThat(resetGameState.secretNumber()).isEqualTo(99);
        assertThat(resetGameState.guesses()).isEmpty();
        assertThat(resetGameState.gameOver()).isFalse();
    }

    @Test
    void getWithCorrectGuessGameOverShowsCorrectResultNotForm() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var gameOverState = new GameState(50, List.of(50), true);
        sessionManager.getSession(sessionId).get().put("game", gameOverState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", sessionId), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body).containsIgnoringCase("correct");
        assertThat(body).containsIgnoringCase("Play Again");
    }

    @Test
    void getWithSevenWrongGuessesGameOverRevealsSecretNumberAndShowsPlayAgain() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 42;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var gameOverState = new GameState(42, List.of(1, 2, 3, 4, 5, 6, 7), true);
        sessionManager.getSession(sessionId).get().put("game", gameOverState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", sessionId), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body).contains("42");
        assertThat(body).containsIgnoringCase("Play Again");
    }

    @Test
    void getResponseBodyContainsUsableFormWithGuessInputAndSubmitButton() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 42;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);
        var request = new Request("GET", "/game", Map.of(), Map.of(), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(body).contains("action=\"/game\"");
        assertThat(body).contains("name=\"guess\"");
        assertThat(body).containsAnyOf("type=\"submit\"", "type='submit'");
    }

    @Test
    void wrongGuessPostReturns302RedirectToGame() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=25".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
    }

    @Test
    void correctGuessPostReturns302RedirectToGame() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=50".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
    }

    @Test
    void getResponseBodyContainsInstructionsWithGuessRangeOneToOneHundred() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 42;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);
        var request = new Request("GET", "/game", Map.of(), Map.of(), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(body).containsIgnoringCase("between");
    }

    @Test
    void getWithInProgressSessionShowsGuessesRemaining() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var gameState = new GameState(50, List.of(30, 40), false);
        sessionManager.getSession(sessionId).get().put("game", gameState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", sessionId), new byte[0]);

        var response = handler.handle(request);

        assertThat(new String(response.body())).contains("5");
    }

    @Test
    void getWithInProgressSessionShowsPriorGuessesWithFeedback() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var gameState = new GameState(50, List.of(30, 60), false);
        sessionManager.getSession(sessionId).get().put("game", gameState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", sessionId), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(body).contains("30");
        assertThat(body).contains("60");
        assertThat(body).containsIgnoringCase("too low");
        assertThat(body).containsIgnoringCase("too high");
    }

    @Test
    void wrongGuessPostWithExistingHistoryReturns302RedirectToGame() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(30, 70), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=40".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
    }

    @Test
    void postWithWrongGuessReturns302RedirectToGame() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 50;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var initialGameState = new GameState(50, List.of(), false);
        sessionManager.getSession(sessionId).get().put("game", initialGameState);

        var request = new Request(
            "POST",
            "/game",
            Map.of("Content-Length", "8"),
            Map.of("session_id", sessionId),
            "guess=30".getBytes()
        );

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers()).containsEntry("Location", "/game");
    }

    @Test
    void gameOverPageAfterSevenWrongGuessesRendersPlayAgainAsPostFormNotLink() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 42;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);

        var sessionId = sessionManager.createSession();
        var gameOverState = new GameState(42, List.of(1, 2, 3, 4, 5, 6, 7), true);
        sessionManager.getSession(sessionId).get().put("game", gameOverState);

        var request = new Request("GET", "/game", Map.of(), Map.of("session_id", sessionId), new byte[0]);

        var response = handler.handle(request);

        var body = new String(response.body());
        assertThat(body).contains("method=\"post\"");
        assertThat(body).contains("action=\"/game\"");
        assertThat(body).containsIgnoringCase("Play Again");
        assertThat(body).doesNotContain("href=\"/game\"");
    }

    @Test
    void newSessionCreatedWithGameStateAndSessionCookieSetOn200Response() {
        var sessionManager = new SessionManager();
        NumberGenerator fakeNumberGenerator = () -> 42;
        var handler = new GameHandler(sessionManager, fakeNumberGenerator);
        var request = new Request("GET", "/game", Map.of(), Map.of(), new byte[0]);

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(200);
        var sessionId = response.cookies().get("session_id");
        assertThat(sessionId).isNotNull().isNotEmpty();
        assertThat(new String(response.body())).contains("<form");
        var session = sessionManager.getSession(sessionId);
        assertThat(session).isPresent();
        var gameState = (GameState) session.get().get("game");
        assertThat(gameState.secretNumber()).isEqualTo(42);
    }
}
