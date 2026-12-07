package com.mentify.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Test-only endpoints that throw, so the two exception handlers can be verified. */
class ErrorProbeControllers {

    record Probe(@NotBlank(message = "name is required") String name) {
    }

    @RestController
    @RequestMapping("/api/test-errors")
    static class Api {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Mentor", 42L);
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Slot already booked");
        }

        @GetMapping("/boom")
        void boom() {
            throw new IllegalStateException("secret internal detail");
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody Probe probe) {
        }
    }

    @Controller
    @RequestMapping("/test-errors")
    static class Web {

        @GetMapping("/forbidden")
        String forbidden() {
            throw new ForbiddenOperationException("Not your session");
        }
    }
}
