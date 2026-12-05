package com.awd.candidat.consumer;

import com.awd.candidat.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * Consommateur asynchrone : reçoit le texte publié par le microservice Job
 * lorsqu'une nouvelle offre est créée, et l'affiche dans la console.
 */
@Service
public class JobConsumer {

    private static final Logger log = LoggerFactory.getLogger(JobConsumer.class);

    @RabbitListener(queues = RabbitMQConfig.JOB_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION   ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
        log.info("Message RabbitMQ reçu depuis jobQueue : {}", message);
    }
}
