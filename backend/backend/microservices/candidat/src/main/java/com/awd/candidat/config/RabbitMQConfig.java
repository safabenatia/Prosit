package com.awd.candidat.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Déclaration de la queue RabbitMQ côté Candidat (consumer).
 * La queue est durable : sa définition survit au redémarrage du broker.
 */
@Configuration
public class RabbitMQConfig {

    public static final String JOB_QUEUE = "jobQueue";

    @Bean
    public Queue jobQueue() {
        return new Queue(JOB_QUEUE, true);
    }
}
