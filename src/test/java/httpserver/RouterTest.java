package httpserver;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class RouterTest {

    @Test
    void resolvesRegisteredHandlerByMethodAndPath() {
        var router = new Router();
        Handler handler = request -> new Response(200, null, null, null);

        router.register("GET", "/hello", handler);
        var resolved = router.resolve("GET", "/hello");

        assertThat(resolved).hasValue(handler);
    }

    @Test
    void returnsEmptyForUnregisteredRoute() {
        var router = new Router();

        var resolved = router.resolve("GET", "/missing");

        assertThat(resolved).isEmpty();
    }
}
