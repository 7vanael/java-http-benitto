package httpserver;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class IndexHandlerTest {

    @Test
    void readsIndexHtmlAndReturns200WithHtmlContentType() {
        var expectedBody = "<h1>Hello</h1>".getBytes();
        FileReader fakeReader = path -> expectedBody;
        var handler = new IndexHandler(fakeReader);
        var request = new Request("GET", "/", Map.of(), Map.of(), new byte[0]);

        var response = handler.handle(request);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo(expectedBody);
        assertThat(response.headers()).containsEntry("Content-Type", "text/html");
    }
}
