package com.awd.job;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class JobCustomHealthIndicator implements HealthIndicator {

    @Value("${job.maintenance:false}")
    private boolean maintenance;

    @Override
    public Health health() {
        if (maintenance) {
            return Health.down()
                    .withDetail("service", "job")
                    .withDetail("raison", "Mode maintenance active")
                    .build();
        }
        return Health.up()
                .withDetail("service", "job")
                .withDetail("message", "Service des offres operationnel")
                .build();
    }
}