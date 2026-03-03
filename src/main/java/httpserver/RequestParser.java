package httpserver;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class RequestParser {

    private static final String CONTENT_LENGTH_HEADER = "Content-Length";
    private static final String COOKIE_HEADER = "Cookie";
    private static final String HEADER_SEPARATOR = ": ";
    private static final String COOKIE_SEPARATOR = "; ";
    private static final int HEADER_SEPARATOR_LENGTH = HEADER_SEPARATOR.length();

    public Request parse(InputStream input) {
        try {
            var requestLine = parseRequestLine(input);
            var headers = parseHeaders(input);
            var cookies = parseCookies(headers);
            var body = parseBody(input, headers);
            return new Request(requestLine.method(), requestLine.path(), headers, cookies, body);
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }

    private record RequestLine(String method, String path) {}

    private String readLine(InputStream input) throws IOException {
        var buffer = new ByteArrayOutputStream();
        int prev = -1;
        int curr;
        while ((curr = input.read()) != -1) {
            if (prev == '\r' && curr == '\n') {
                var bytes = buffer.toByteArray();
                return new String(bytes, 0, bytes.length - 1);
            }
            buffer.write(curr);
            prev = curr;
        }
        return buffer.toString();
    }

    private RequestLine parseRequestLine(InputStream input) throws IOException {
        var parts = readLine(input).split(" ");
        return new RequestLine(parts[0], parts[1]);
    }

    private Map<String, String> parseHeaders(InputStream input) throws IOException {
        var headers = new HashMap<String, String>();
        var line = readLine(input);
        while (line != null && !line.isEmpty()) {
            var separatorIndex = line.indexOf(HEADER_SEPARATOR);
            var name = line.substring(0, separatorIndex);
            var value = line.substring(separatorIndex + HEADER_SEPARATOR_LENGTH);
            headers.put(name, value);
            line = readLine(input);
        }
        return headers;
    }

    private Map<String, String> parseCookies(Map<String, String> headers) {
        var cookieHeader = headers.get(COOKIE_HEADER);
        if (cookieHeader == null) {
            return Map.of();
        }
        var cookies = new HashMap<String, String>();
        var pairs = cookieHeader.split(COOKIE_SEPARATOR);
        for (var pair : pairs) {
            var keyValue = pair.split("=");
            cookies.put(keyValue[0], keyValue[1]);
        }
        return cookies;
    }

    private byte[] parseBody(InputStream input, Map<String, String> headers) throws IOException {
        var contentLength = headers.get(CONTENT_LENGTH_HEADER);
        if (contentLength == null) {
            return new byte[0];
        }
        var length = Integer.parseInt(contentLength);
        var buffer = new byte[length];
        var bytesRead = 0;
        while (bytesRead < length) {
            var count = input.read(buffer, bytesRead, length - bytesRead);
            if (count == -1) {
                break;
            }
            bytesRead += count;
        }
        return buffer;
    }
}
