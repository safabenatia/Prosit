package com.awd.candidat.client;

import com.awd.candidat.dto.JobDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Client HTTP déclaratif vers le microservice Job.
 *
 * L'URL est configurable : par défaut elle pointe directement sur le port 8082.
 * Pour passer par Eureka, vider job.service.url (la propriété peut être laissée
 * vide pour laisser Spring Cloud LoadBalancer résoudre le service "job").
 */
@FeignClient(name = "job", url = "${job.service.url:http://localhost:8082}")
public interface JobClient {

    @GetMapping("/api/jobs")
    List<JobDTO> findAll();

    @GetMapping("/api/jobs/{id}")
    JobDTO findById(@PathVariable("id") Long id);
}
