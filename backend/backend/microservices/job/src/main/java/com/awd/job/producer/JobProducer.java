package com.awd.job.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Producteur asynchrone : publie un message texte dans la queue "jobQueue"
 * (déclarée par le microservice Candidat) via l'exchange par défaut.
 */
@Service
public class JobProducer {

    private static final Logger log = LoggerFactory.getLogger(JobProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend("jobQueue", message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
        log.info("Message publié dans jobQueue : {}", message);
    }
}
