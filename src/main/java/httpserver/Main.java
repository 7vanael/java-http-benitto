package httpserver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

public class Main {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        var sessionManager = new SessionManager();
        NumberGenerator numberGenerator = () -> ThreadLocalRandom.current().nextInt(1, 101);
        FileReader fileReader = path -> readFile(path);

        var gameHandler = new GameHandler(sessionManager, numberGenerator);

        var router = new Router();
        router.register("GET", "/", new IndexHandler(fileReader));
        router.register("GET", "/game", gameHandler);
        router.register("POST", "/game", gameHandler);

        var server = new Server(PORT, router);
        System.out.println("Server started on port " + PORT);
        server.start();
    }

    private static byte[] readFile(String path) {
        try {
            return Files.readAllBytes(Path.of(path));
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }
}
