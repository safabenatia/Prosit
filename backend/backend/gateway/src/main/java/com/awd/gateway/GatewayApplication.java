package com.awd.gateway;

import com.awd.loadbalancer.CandidatLoadBalancerConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClients;

@SpringBootApplication
@EnableDiscoveryClient
// Question 3 : stratégie Random appliquée uniquement au service "candidat".
// Les autres services gardent la stratégie par défaut (Round Robin).
@LoadBalancerClients({
        @LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
})
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
