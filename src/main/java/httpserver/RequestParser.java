package httpserver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class RequestParser {

    private static final String CONTENT_LENGTH_HEADER = "Content-Length";
    private static final String COOKIE_HEADER = "Cookie";
    private static final String HEADER_SEPARATOR = ": ";
    private static final String COOKIE_SEPARATOR = "; ";
    private static final int HEADER_SEPARATOR_LENGTH = HEADER_SEPARATOR.length();

    public static Request parse(InputStream input) {
        var reader = new BufferedReader(new InputStreamReader(input));
        try {
            var requestLine = parseRequestLine(reader);
            var headers = parseHeaders(reader);
            var cookies = parseCookies(headers);
            var body = parseBody(reader, headers);
            return new Request(requestLine.method(), requestLine.path(), headers, cookies, body);
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }

    private record RequestLine(String method, String path) {}

    private static RequestLine parseRequestLine(BufferedReader reader) throws IOException {
        var parts = reader.readLine().split(" ");
        return new RequestLine(parts[0], parts[1]);
    }

    private static Map<String, String> parseHeaders(BufferedReader reader) throws IOException {
        var headers = new HashMap<String, String>();
        var line = reader.readLine();
        while (line != null && !line.isEmpty()) {
            var separatorIndex = line.indexOf(HEADER_SEPARATOR);
            var name = line.substring(0, separatorIndex);
            var value = line.substring(separatorIndex + HEADER_SEPARATOR_LENGTH);
            headers.put(name, value);
            line = reader.readLine();
        }
        return headers;
    }

    private static Map<String, String> parseCookies(Map<String, String> headers) {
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

    private static byte[] parseBody(BufferedReader reader, Map<String, String> headers) throws IOException {
        var contentLength = headers.get(CONTENT_LENGTH_HEADER);
        if (contentLength == null) {
            return new byte[0];
        }
        var length = Integer.parseInt(contentLength);
        var buffer = new char[length];
        var bytesRead = 0;
        while (bytesRead < length) {
            var count = reader.read(buffer, bytesRead, length - bytesRead);
            bytesRead += count;
        }
        return new String(buffer).getBytes();
    }
}
