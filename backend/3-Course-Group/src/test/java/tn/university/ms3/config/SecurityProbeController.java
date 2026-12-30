package tn.university.ms3.config;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SecurityProbeController {

    @GetMapping(value = "/api/security-test", produces = MediaType.TEXT_PLAIN_VALUE)
    public String probe() {
        return "ok";
    }

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public String apiDocs() {
        return "{}";
    }

    @GetMapping(value = "/actuator/prometheus", produces = MediaType.TEXT_PLAIN_VALUE)
    public String prometheus() {
        return "ms3_test_metric 1\n";
    }
}
