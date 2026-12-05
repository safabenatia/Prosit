package com.awd.gateway;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Bonus : réponse de repli utilisée par le CircuitBreaker de la route CANDIDAT
 * (fallbackUri=forward:/fallback/candidat).
 */
@RestController
public class GatewayFallbackController {

    @GetMapping("/fallback/candidat")
    public Mono<ResponseEntity<Map<String, Object>>> candidatFallback() {
        return Mono.just(ResponseEntity.ok(Map.of(
                "message", "Service Candidat temporairement indisponible",
                "degraded", true)));
    }
}
