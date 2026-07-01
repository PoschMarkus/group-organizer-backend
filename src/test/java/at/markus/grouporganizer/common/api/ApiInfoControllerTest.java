package at.markus.grouporganizer.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ApiInfoControllerTest {

    @Test
    void returnsApplicationInformation() {
        Instant fixedTime = Instant.parse("2026-06-30T12:00:00Z");
        Clock clock = Clock.fixed(fixedTime, ZoneOffset.UTC);
        ApiInfoController controller = new ApiInfoController(clock);

        ApiInfoResponse response = controller.getInfo();

        assertThat(response.application()).isEqualTo("group-organizer-backend");
        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.serverTime()).isEqualTo(fixedTime);
    }
}
