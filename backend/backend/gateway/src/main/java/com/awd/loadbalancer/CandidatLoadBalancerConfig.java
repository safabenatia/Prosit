package com.awd.loadbalancer;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Question 3 : remplace Round Robin par Random pour le service "candidat" uniquement.
 * La portée est garantie par @LoadBalancerClient(name = "candidat", ...) dans GatewayApplication.
 *
 * Important : cette classe est volontairement placée hors du package scanné
 * com.awd.gateway. Sinon, son bean ReactorLoadBalancer serait aussi enregistré dans
 * le contexte principal et le @ConditionalOnMissingBean du Round Robin par défaut
 * ne s'appliquerait plus aux autres services : Random deviendrait global.
 */
@Configuration
public class CandidatLoadBalancerConfig {

    @Bean
    public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(
            Environment environment,
            LoadBalancerClientFactory loadBalancerClientFactory) {
        String serviceId = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new RandomLoadBalancer(
                loadBalancerClientFactory.getLazyProvider(serviceId, ServiceInstanceListSupplier.class),
                serviceId);
    }
}
