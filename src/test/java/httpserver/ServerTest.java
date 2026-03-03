package httpserver;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ServerTest {

    @Test
    void constructorAcceptsPortAndRouter() {
        var server = new Server(8080, new Router());

        assertThat(server).isNotNull();
    }
}
