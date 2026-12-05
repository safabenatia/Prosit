package com.awd.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.RoundRobinLoadBalancer;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.profiles.active=static",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/Job_Board_Realm/protocol/openid-connect/certs"
})
class GatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private LoadBalancerClientFactory loadBalancerClientFactory;

    @Test
    void staticRoutesAreLoaded() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        assertThat(routes)
                .extracting(Route::getId)
                .contains("CANDIDAT", "JOB", "CANDIDATURE", "MEETING", "NOTIFICATION");
    }

    @Test
    void candidatRouteTargetsTheRealCandidatPortInStaticMode() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        assertThat(routes).filteredOn(route -> route.getId().equals("CANDIDAT"))
                .singleElement()
                .satisfies(route -> assertThat(route.getUri().toString())
                        .isEqualTo("http://localhost:8081"));
    }

    @Test
    void randomLoadBalancerIsScopedToCandidatOnly() {
        ReactorLoadBalancer<ServiceInstance> candidat = loadBalancerClientFactory
                .getInstance("candidat", ReactorLoadBalancer.class);
        ReactorLoadBalancer<ServiceInstance> job = loadBalancerClientFactory
                .getInstance("job", ReactorLoadBalancer.class);

        assertThat(candidat).isInstanceOf(RandomLoadBalancer.class);
        assertThat(job).isInstanceOf(RoundRobinLoadBalancer.class);
    }
}
