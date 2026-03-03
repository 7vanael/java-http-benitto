package httpserver;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private final int port;
    private final Router router;

    public Server(int port, Router router) {
        this.port = port;
        this.router = router;
    }

    public void start() throws IOException {
        var serverSocket = new ServerSocket(port);
        while (true) {
            var socket = serverSocket.accept();
            new Thread(() -> handleConnection(socket)).start();
        }
    }

    private void handleConnection(Socket socket) {
        try {
            var handler = new ConnectionHandler(router, new RequestParser(), new ResponseWriter());
            handler.handle(socket.getInputStream(), socket.getOutputStream());
            socket.close();
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
    }
}
