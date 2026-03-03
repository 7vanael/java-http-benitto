package httpserver;

import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class RequestParserTest {

    private Request parseRaw(String raw) {
        return RequestParser.parse(new ByteArrayInputStream(raw.getBytes()));
    }

    @Test
    void parsesMethodAndPathFromGetRequest() {
        var request = parseRaw("GET /hello HTTP/1.1\r\nHost: localhost\r\n\r\n");

        assertThat(request.method()).isEqualTo("GET");
        assertThat(request.path()).isEqualTo("/hello");
    }

    @Test
    void parsesHeadersIntoMap() {
        var request = parseRaw("GET / HTTP/1.1\r\nHost: localhost\r\nContent-Type: text/html\r\nAccept: */*\r\n\r\n");

        assertThat(request.headers())
            .containsEntry("Host", "localhost")
            .containsEntry("Content-Type", "text/html")
            .containsEntry("Accept", "*/*");
    }

    @Test
    void parsesCookiesFromCookieHeader() {
        var request = parseRaw("GET /dashboard HTTP/1.1\r\nHost: localhost\r\nCookie: session_id=abc123; theme=dark\r\n\r\n");

        assertThat(request.cookies())
            .containsEntry("session_id", "abc123")
            .containsEntry("theme", "dark");
    }

    @Test
    void parsesBodyUsingContentLengthHeader() {
        var request = parseRaw("POST /game HTTP/1.1\r\nHost: localhost\r\nContent-Length: 8\r\n\r\nguess=42");

        assertThat(request.body()).isEqualTo("guess=42".getBytes());
    }
}
