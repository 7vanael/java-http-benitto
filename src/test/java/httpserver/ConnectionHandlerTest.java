package httpserver;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ConnectionHandlerTest {

    @Test
    void routesRequestAndWritesResponseToOutputStream() {
        var router = new Router();
        router.register("GET", "/", request -> new Response(200, Map.of(), Map.of(), "Hello".getBytes()));
        var rawRequest = "GET / HTTP/1.1\r\nHost: localhost\r\n\r\n".getBytes();
        var input = new ByteArrayInputStream(rawRequest);
        var output = new ByteArrayOutputStream();

        new ConnectionHandler(router, new RequestParser(), new ResponseWriter()).handle(input, output);

        var responseText = output.toString();
        assertThat(responseText).contains("HTTP/1.1 200 OK");
        assertThat(responseText).contains("Hello");
    }
}
