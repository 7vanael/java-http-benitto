package httpserver;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

public class ConnectionHandler {

    private static final Response NOT_FOUND = new Response(404, Map.of(), Map.of(), new byte[0]);

    private final Router router;
    private final RequestParser requestParser;
    private final ResponseWriter responseWriter;

    public ConnectionHandler(Router router, RequestParser requestParser, ResponseWriter responseWriter) {
        this.router = router;
        this.requestParser = requestParser;
        this.responseWriter = responseWriter;
    }

    public void handle(InputStream input, OutputStream output) {
        var request = requestParser.parse(input);
        var response = router.resolve(request.method(), request.path())
                .map(handler -> handler.handle(request))
                .orElse(NOT_FOUND);
        responseWriter.write(response, output);
    }
}
