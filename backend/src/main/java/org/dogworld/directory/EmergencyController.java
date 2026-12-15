package org.dogworld.directory;

import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone: an emergency never waits behind a sign-in. */
@RestController
class EmergencyController {

    private final EmergencyService service;

    EmergencyController(EmergencyService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/emergency")
    EmergencyService.Emergency emergency(@RequestParam(defaultValue = "Bengaluru") @Size(max = 60) String city) {
        return service.find(city.strip());
    }
}
