package org.dogworld.shared;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PingController {

    record Ping(String status) {
    }

    @GetMapping("/api/v1/ping")
    Ping ping() {
        return new Ping("ok");
    }
}
