package com.awd.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.Map;
import java.util.function.Function;

/**
 * Routes de la Gateway.
 *
 * - Profil par défaut : configuration DYNAMIQUE avec Eureka (lb://nom-du-service).
 * - Profil "static" : configuration STATIQUE (http://localhost:port), sans Eureka.
 *
 * Les préfixes d'entrée (/candidat, /jobs, ...) sont plus courts que les chemins réels
 * des microservices (/api/candidates, /api/jobs, ...) : un filtre RewritePath fait la
 * correspondance. Les routes *-DOCS sont déclarées avant les routes génériques pour que
 * /candidat/v3/api-docs pointe vers /v3/api-docs et non vers /api/candidates/v3/api-docs.
 */
@Configuration
public class GatewayRoutesConfig {

    private static final Map<String, String> STATIC_URIS = Map.of(
            "candidat", "http://localhost:8081",
            "job", "http://localhost:8082",
            "meeting", "http://localhost:8083",
            "notification", "http://localhost:8084",
            "candidature", "http://localhost:8085");

    @Bean
    @Profile("!static")
    public RouteLocator dynamicRoutes(RouteLocatorBuilder builder) {
        return buildRoutes(builder, service -> "lb://" + service);
    }

    @Bean
    @Profile("static")
    public RouteLocator staticRoutes(RouteLocatorBuilder builder) {
        return buildRoutes(builder, STATIC_URIS::get);
    }

    private RouteLocator buildRoutes(RouteLocatorBuilder builder, Function<String, String> uriOf) {
        return builder.routes()

                // ---------- Candidat (Circuit Breaker sur la route API) ----------
                .route("CANDIDAT-DOCS", r -> r.path("/candidat/v3/api-docs")
                        .filters(f -> f.rewritePath("/candidat/v3/api-docs", "/v3/api-docs"))
                        .uri(uriOf.apply("candidat")))
                .route("CANDIDAT", r -> r.path("/candidat", "/candidat/**")
                        .filters(f -> f
                                .rewritePath("/candidat(?<remaining>/.*|)", "/api/candidates${remaining}")
                                .circuitBreaker(c -> c.setName("candidatCB")
                                        .setFallbackUri("forward:/fallback/candidat")))
                        .uri(uriOf.apply("candidat")))

                // ---------- Job ----------
                .route("JOB-DOCS", r -> r.path("/jobs/v3/api-docs")
                        .filters(f -> f.rewritePath("/jobs/v3/api-docs", "/v3/api-docs"))
                        .uri(uriOf.apply("job")))
                .route("JOB", r -> r.path("/jobs", "/jobs/**")
                        .filters(f -> f.rewritePath("/jobs(?<remaining>/.*|)", "/api/jobs${remaining}"))
                        .uri(uriOf.apply("job")))

                // ---------- Candidature ----------
                .route("CANDIDATURE", r -> r.path("/candidature", "/candidature/**")
                        .filters(f -> f.rewritePath("/candidature(?<remaining>/.*|)",
                                "/mic3/candidature${remaining}"))
                        .uri(uriOf.apply("candidature")))

                // ---------- Meeting ----------
                .route("MEETING-DOCS", r -> r.path("/meeting/v3/api-docs")
                        .filters(f -> f.rewritePath("/meeting/v3/api-docs", "/v3/api-docs"))
                        .uri(uriOf.apply("meeting")))
                .route("MEETING-HEALTH", r -> r.path("/meeting/health", "/meeting/info")
                        .filters(f -> f.rewritePath("/meeting/(?<remaining>.*)", "/${remaining}"))
                        .uri(uriOf.apply("meeting")))
                .route("MEETING", r -> r.path("/meeting", "/meeting/**")
                        .filters(f -> f.rewritePath("/meeting(?<remaining>/.*|)",
                                "/api/meetings${remaining}"))
                        .uri(uriOf.apply("meeting")))

                // ---------- Notification ----------
                .route("NOTIFICATION-DOCS", r -> r.path("/notification/v3/api-docs")
                        .filters(f -> f.rewritePath("/notification/v3/api-docs", "/v3/api-docs"))
                        .uri(uriOf.apply("notification")))
                .route("NOTIFICATION-HEALTH", r -> r.path("/notification/health", "/notification/info")
                        .filters(f -> f.rewritePath("/notification/(?<remaining>.*)", "/${remaining}"))
                        .uri(uriOf.apply("notification")))
                .route("NOTIFICATION", r -> r.path("/notification", "/notification/**")
                        .filters(f -> f.rewritePath("/notification(?<remaining>/.*|)",
                                "/api/notifications${remaining}"))
                        .uri(uriOf.apply("notification")))

                .build();
    }
}
