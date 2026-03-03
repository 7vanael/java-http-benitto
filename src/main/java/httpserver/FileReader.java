package httpserver;

@FunctionalInterface
public interface FileReader {
    byte[] read(String path);
}
