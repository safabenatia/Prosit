package com.awd.job;

import com.awd.job.dto.JobRequest;
import com.awd.job.entity.Category;
import com.awd.job.repository.CategoryRepository;
import com.awd.job.service.JobService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie que la création d'un Job publie bien le message texte attendu
 * dans RabbitMQ, sans démarrer le broker : le RabbitTemplate est remplacé
 * par une sous-classe qui enregistre les messages envoyés.
 */
@SpringBootTest
@Import(JobRabbitPublicationTest.RecordingConfig.class)
class JobRabbitPublicationTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RecordingRabbitTemplate rabbitTemplate;

    @Test
    void creatingAJobPublishesANotification() {
        Category category = categoryRepository.save(new Category("IT", "Informatique"));

        jobService.create(new JobRequest("Développeur Java", "Développement de microservices",
                true, LocalDate.of(2026, 11, 16), category.getId()));

        assertThat(rabbitTemplate.messages)
                .containsExactly("Nouvelle offre disponible : Développeur Java");
    }

    @TestConfiguration
    static class RecordingConfig {

        @Bean
        @Primary
        RecordingRabbitTemplate recordingRabbitTemplate(ConnectionFactory connectionFactory) {
            return new RecordingRabbitTemplate(connectionFactory);
        }
    }

    static class RecordingRabbitTemplate extends RabbitTemplate {

        private final List<String> messages = new ArrayList<>();

        RecordingRabbitTemplate(ConnectionFactory connectionFactory) {
            super(connectionFactory);
        }

        @Override
        public void convertAndSend(String routingKey, Object object) {
            messages.add(String.valueOf(object));
        }
    }
}
