package httpserver;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ResponseWriterTest {

    @Test
    void writesStatusLineHeadersAndBody() {
        var body = "Hello World".getBytes();
        var response = new Response(200, Map.of(), Map.of(), body);
        var output = new ByteArrayOutputStream();

        new ResponseWriter().write(response, output);

        var expected = "HTTP/1.1 200 OK\r\n" +
            "Content-Length: 11\r\n" +
            "\r\n" +
            "Hello World";
        assertThat(output.toString()).isEqualTo(expected);
    }

    @Test
    void writesCustomHeaders() {
        var body = "<h1>Hi</h1>".getBytes();
        var headers = Map.of("Content-Type", "text/html");
        var response = new Response(200, headers, Map.of(), body);
        var output = new ByteArrayOutputStream();

        new ResponseWriter().write(response, output);

        assertThat(output.toString()).contains("Content-Type: text/html\r\n");
    }

    @Test
    void writesCookiesAsSetCookieHeaders() {
        var body = "OK".getBytes();
        var cookies = Map.of("session_id", "abc123");
        var response = new Response(200, Map.of(), cookies, body);
        var output = new ByteArrayOutputStream();

        new ResponseWriter().write(response, output);

        assertThat(output.toString()).contains("Set-Cookie: session_id=abc123\r\n");
    }

    @Test
    void writesRedirectResponseWithLocationHeader() {
        var headers = Map.of("Location", "/game");
        var response = new Response(302, headers, Map.of(), new byte[0]);
        var output = new ByteArrayOutputStream();

        new ResponseWriter().write(response, output);

        assertThat(output.toString()).contains("HTTP/1.1 302 Found");
        assertThat(output.toString()).contains("Location: /game");
    }
}
