package httpserver;

@FunctionalInterface
public interface Handler {
    Response handle(Request request);
}
