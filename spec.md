What We're Building
A from-scratch HTTP server using java.net.ServerSocket — no HTTP libraries. Extensible routing, session support, serving static HTML and a stateful guessing game.
Architecture
Server (accept loop, thread-per-connection)
  └─ ConnectionHandler (orchestrates the pipeline for a single connection)
       ├─ RequestParser: raw bytes from socket → Request record
       ├─ Router: (method, path) → Handler lookup, exact match
       ├─ Handler: Request → Response (functional interface)
       ├─ SessionManager: ConcurrentHashMap<String, Map<String, Object>> keyed by UUID session IDs
       └─ ResponseWriter: Response record → raw bytes to socket
Core Records
- Request — method (String), path (String), headers (Map<String, String>), cookies (Map<String, String>), body (byte[])
- Response — status code (int), headers (Map<String, String>), cookies (Map<String, String>), body (byte[])
- GameState — secretNumber (int), guesses (List<Integer>), gameOver (boolean)
Routing
- Routes registered as (method, path) → Handler
- Exact string match on both method and path
- No path parameters yet, but design shouldn't preclude adding them later
Session Design
- Lazy creation — sessions only created when a handler needs one (e.g., the game handler)
- Continuity — if a request carries a valid session_id cookie, any handler can access it; it's just a cookie in request.cookies()
- Session store — SessionManager holds a ConcurrentHashMap<String, Map<String, Object>>. Session is a general-purpose map; handlers store domain state under named keys (e.g., "game" → GameState)
- Session ID — UUID.randomUUID()
- Cookie handling — handler checks request.cookies() for session_id, calls SessionManager to create if absent, adds session_id to response.cookies(). ResponseWriter serializes cookies as Set-Cookie headers. RequestParser parses Cookie header into the request cookies map.
- Expiry — 3-hour TTL, low priority, not needed for initial implementation
Cookies as First-Class Fields
- Cookies are a dedicated Map<String, String> on both Request and Response, separate from headers
- RequestParser extracts and parses the Cookie header into this map
- ResponseWriter converts the response cookies map into Set-Cookie header lines
- Headers remain Map<String, String> — no multi-value concern since cookies are handled separately
Handler Contract
- Functional interface: Response handle(Request request)
- Pure in/out — handler never sees a socket
- Handler is fully responsible for its own session logic (check cookie, create session if needed, set cookie on response)
- If session boilerplate becomes repetitive across handlers, extract a utility — but not preemptively
Two Initial Endpoints
1. Hello World — GET /
- Serves a static index.html file from disk
- No session needed
2. Guessing Game — GET /game and POST /game
- GET /game — shows the game form (or current game state if one exists in session)
- POST /game — processes a guess submission
- Secret number 1–100, 7 attempts max
- Tracks all prior guesses, tells user "too high" / "too low" / "correct"
- After 7 wrong guesses: game over, reveal number, show "Play Again" button
- On correct guess: congratulations, show "Play Again" button
- "Play Again" resets the GameState in the session, does not reset the session itself
Concurrency
- Thread-per-connection model
- SessionManager must be thread-safe (ConcurrentHashMap)
HTTP Scope
- HTTP/1.1, GET and POST only
- Minimal parsing: method, path, headers, body — not trying to be spec-compliant
- Body as byte[] to avoid a painful String→binary refactor if file/image support is added later
Explicitly Deferred
- Path parameters in routing
- Multipart/file upload support
- Session expiry/cleanup
- Middleware/filter chain
- Any HTTP methods beyond GET/POST
Key Design Principle
SOLID throughout — each component has one job, and the boundaries are drawn so that adding new capabilities (path params, new content types, more HTTP methods) means adding new code, not rewriting existing code.
---
This is ready for implementation. The design is well-constrained and the boundaries are clear. When you're ready, a coding agent can pick this up and start with TDD — probably beginning with RequestParser (easiest to test in isolation) and working outward.