# Java HTTP Server

A from-scratch HTTP server built on `java.net.ServerSocket` — no HTTP libraries. Features extensible routing, cookie-based sessions, static file serving, and a stateful number-guessing game.

## Requirements

- Java 21
- Gradle (wrapper included)

## Running

```bash
./gradlew run
```

Server starts on port 8080. Place `index.html` in the working directory (project root).

## Playing the Game

Open a browser and navigate to:

- `http://localhost:8080/` — home page with link to the game
- `http://localhost:8080/game` — start or resume a guessing game

Guess a number between 1 and 100. You have 7 attempts. After a correct guess or 7 wrong guesses, click "Play Again" to reset — your session is preserved.

## Running Tests

```bash
./gradlew test
```

## Architecture

```
Server (accept loop, thread-per-connection)
  └─ ConnectionHandler (orchestrates the pipeline for a single connection)
       ├─ RequestParser:   raw bytes → Request
       ├─ Router:          (method, path) → Handler
       ├─ Handler:         Request → Response
       ├─ SessionManager:  UUID-keyed session store (ConcurrentHashMap)
       └─ ResponseWriter:  Response → raw bytes
```

### Key Design Decisions

**No HTTP libraries.** Parsing and serialization are hand-rolled against the HTTP/1.1 wire format — request line, headers, `Cookie` / `Set-Cookie`, body via `Content-Length`.

**Cookies as first-class fields.** `Request` and `Response` each carry a dedicated `Map<String, String>` for cookies, separate from headers. `RequestParser` extracts the `Cookie` header into this map; `ResponseWriter` serializes it as `Set-Cookie` lines.

**Dependency injection throughout.** `FileReader`, `NumberGenerator`, `RequestParser`, `ResponseWriter`, and `SessionManager` are all injected — no static calls in business logic. This makes every component testable in isolation without mocking frameworks.

**Sessions are lazy.** `SessionManager` only creates a session when a handler needs one. Sessions are general-purpose `Map<String, Object>` — handlers store domain state under named keys (e.g. `"game" → GameState`).

**Records for data.** `Request`, `Response`, and `GameState` are Java records — immutable, with `equals`/`hashCode` for free. `GameState` is never mutated; updated instances are created and stored back into the session.

## Project Structure

```
src/
  main/java/httpserver/
    Main.java             — wires components and starts the server
    Server.java           — accept loop, thread-per-connection
    ConnectionHandler.java — parse → route → handle → write
    Router.java           — (method, path) → Handler registry
    Handler.java          — functional interface: Request → Response
    RequestParser.java    — InputStream → Request
    ResponseWriter.java   — Response → OutputStream
    Request.java          — record: method, path, headers, cookies, body
    Response.java         — record: statusCode, headers, cookies, body
    SessionManager.java   — ConcurrentHashMap session store
    IndexHandler.java     — GET /: serves index.html via FileReader
    GameHandler.java      — GET+POST /game: guessing game logic
    GameState.java        — record: secretNumber, guesses, gameOver
    FileReader.java       — functional interface for file I/O
    NumberGenerator.java  — functional interface for random number generation

  test/java/httpserver/
    RequestParserTest.java
    ResponseWriterTest.java
    RouterTest.java
    SessionManagerTest.java
    ConnectionHandlerTest.java
    IndexHandlerTest.java
    GameHandlerTest.java
    ServerTest.java
```

## Explicitly Out of Scope

- Path parameters in routing
- Multipart / file upload
- Session expiry
- Middleware / filter chain
- HTTP methods beyond GET and POST
