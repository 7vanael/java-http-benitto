package httpserver;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

public class ResponseWriter {

    private static final Map<Integer, String> REASON_PHRASES = Map.of(200, "OK", 302, "Found");

    public void write(Response response, OutputStream output) {
        try {
            var reasonPhrase = REASON_PHRASES.get(response.statusCode());
            var statusLine = "HTTP/1.1 " + response.statusCode() + " " + reasonPhrase + "\r\n";
            var contentLength = "Content-Length: " + response.body().length + "\r\n";
            output.write(statusLine.getBytes());
            output.write(contentLength.getBytes());
            for (var header : response.headers().entrySet()) {
                output.write((header.getKey() + ": " + header.getValue() + "\r\n").getBytes());
            }
            for (var cookie : response.cookies().entrySet()) {
                output.write(("Set-Cookie: " + cookie.getKey() + "=" + cookie.getValue() + "\r\n").getBytes());
            }
            output.write("\r\n".getBytes());
            output.write(response.body());
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }
}
