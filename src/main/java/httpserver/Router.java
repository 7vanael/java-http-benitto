package httpserver;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Router {
    private final Map<String, Handler> routes = new HashMap<>();

    public void register(String method, String path, Handler handler) {
        routes.put(method + " " + path, handler);
    }

    public Optional<Handler> resolve(String method, String path) {
        return Optional.ofNullable(routes.get(method + " " + path));
    }
}
