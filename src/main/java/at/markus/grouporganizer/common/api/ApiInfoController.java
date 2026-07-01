package at.markus.grouporganizer.common.api;

import java.time.Clock;
import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/info")
public class ApiInfoController {

    private final Clock clock;

    public ApiInfoController() {
        this(Clock.systemUTC());
    }

    ApiInfoController(Clock clock) {
        this.clock = clock;
    }

    @GetMapping
    public ApiInfoResponse getInfo() {
        return new ApiInfoResponse(
                "group-organizer-backend",
                "UP",
                Instant.now(clock)
        );
    }
}
