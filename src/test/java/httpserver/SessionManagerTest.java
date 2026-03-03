package httpserver;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class SessionManagerTest {

    @Test
    void createSessionReturnsNonEmptyIdAndSessionIsRetrievable() {
        var sessionManager = new SessionManager();

        var sessionId = sessionManager.createSession();

        assertThat(sessionId).isNotNull().isNotEmpty();
        assertThat(sessionManager.getSession(sessionId)).isPresent();
    }
}
