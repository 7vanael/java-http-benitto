package httpserver;

import java.util.Map;

public record Request(
    String method,
    String path,
    Map<String, String> headers,
    Map<String, String> cookies,
    byte[] body
) {}
