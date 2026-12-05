package com.awd.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(controllers = GatewayFallbackController.class)
class GatewayFallbackControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void candidatFallbackReturnsDegradedResponse() {
        webTestClient.get().uri("/fallback/candidat")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.degraded").isEqualTo(true)
                .jsonPath("$.message").isEqualTo("Service Candidat temporairement indisponible");
    }
}
