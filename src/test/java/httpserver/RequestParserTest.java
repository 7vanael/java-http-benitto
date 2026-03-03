package httpserver;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class RequestParserTest {

    private static class BlockingSocketStream extends InputStream {
        private final byte[] data;
        private int position = 0;
        private final CountDownLatch neverReleased = new CountDownLatch(1);

        BlockingSocketStream(byte[] data) {
            this.data = data;
        }

        @Override
        public int read() throws IOException {
            if (position < data.length) {
                return data[position++] & 0xFF;
            }
            try {
                neverReleased.await();
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
            }
            return -1;
        }
    }

    private Request parseRaw(String raw) {
        var parser = new RequestParser();
        return parser.parse(new ByteArrayInputStream(raw.getBytes()));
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

    @Test
    void parsesBodyFromNonEofStream() throws Exception {
        var raw = "POST /game HTTP/1.1\r\nHost: localhost\r\nContent-Length: 8\r\n\r\nguess=42";
        var stream = new BlockingSocketStream(raw.getBytes());
        var parser = new RequestParser();

        var future = CompletableFuture.supplyAsync(() -> parser.parse(stream));

        var timedOut = false;
        Request request = null;
        try {
            request = future.get(2, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException ignored) {
            timedOut = true;
        }

        assertThat(timedOut).as("parse hung waiting for more data").isFalse();
        assertThat(request.body()).isEqualTo("guess=42".getBytes());
    }

    @Test
    void parsesCookiesFromPostRequestWithContentTypeAndBody() throws Exception {
        var raw = "POST /game HTTP/1.1\r\nHost: localhost:8080\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: 8\r\nCookie: session_id=abc-123\r\n\r\nguess=50";
        var stream = new BlockingSocketStream(raw.getBytes());
        var parser = new RequestParser();

        var future = CompletableFuture.supplyAsync(() -> parser.parse(stream));

        var timedOut = false;
        Request request = null;
        try {
            request = future.get(2, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException ignored) {
            timedOut = true;
        }

        assertThat(timedOut).as("parse hung waiting for more data").isFalse();
        assertThat(request.cookies()).containsEntry("session_id", "abc-123");
        assertThat(request.body()).isEqualTo("guess=50".getBytes());
    }
}
