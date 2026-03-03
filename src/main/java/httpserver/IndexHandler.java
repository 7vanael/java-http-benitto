package httpserver;

import java.util.Map;

public class IndexHandler implements Handler {
    private final FileReader fileReader;

    public IndexHandler(FileReader fileReader) {
        this.fileReader = fileReader;
    }

    @Override
    public Response handle(Request request) {
        var body = fileReader.read("index.html");
        return new Response(200, Map.of("Content-Type", "text/html"), Map.of(), body);
    }
}
