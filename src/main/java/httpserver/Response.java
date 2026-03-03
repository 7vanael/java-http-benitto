package httpserver;

import java.util.Map;

public record Response(
    int statusCode,
    Map<String, String> headers,
    Map<String, String> cookies,
    byte[] body
) {}
