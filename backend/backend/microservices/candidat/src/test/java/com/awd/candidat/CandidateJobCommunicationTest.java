package com.awd.candidat;

import com.awd.candidat.client.JobClient;
import com.awd.candidat.dto.JobDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie la communication synchrone Candidat -> Job sans démarrer le
 * microservice Job ni Eureka : le client Feign est remplacé par un mock.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CandidateJobCommunicationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private JobClient jobClient;

    private long createCandidate(String email) throws Exception {
        String json = mvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\":\"Sami\",\"lastname\":\"Ben\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("id").asLong();
    }

    private FeignException.NotFound jobNotFound(long jobId) {
        Request request = Request.create("GET", "http://localhost:8082/api/jobs/" + jobId,
                Map.of(), null, StandardCharsets.UTF_8);
        return new FeignException.NotFound("Job " + jobId + " not found", request, null, Map.of());
    }

    @Test
    void listsJobsThroughFeign() throws Exception {
        given(jobClient.findAll()).willReturn(List.of(
                new JobDTO(1L, "Java Spring Boot Developer", true),
                new JobDTO(2L, "Web Developer", false)));

        mvc.perform(get("/api/candidates/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Java Spring Boot Developer"))
                .andExpect(jsonPath("$[1].available").value(false));
    }

    @Test
    void readsOneJobThroughFeign() throws Exception {
        given(jobClient.findById(7L)).willReturn(new JobDTO(7L, "Data Engineer", true));

        mvc.perform(get("/api/candidates/jobs/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Data Engineer"));
    }

    @Test
    void savesAndListsFavoriteJobsThroughFeign() throws Exception {
        long candidateId = createCandidate("favoris@example.com");
        given(jobClient.findById(2L)).willReturn(new JobDTO(2L, "Web Developer", false));

        mvc.perform(post("/api/candidates/" + candidateId + "/favorite-jobs/2"))
                .andExpect(status().isOk())
                .andExpect(content().string("Job saved as favorite successfully."));

        mvc.perform(get("/api/candidates/" + candidateId + "/favorite-jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].name").value("Web Developer"));

        verify(jobClient, org.mockito.Mockito.times(2)).findById(2L);
    }

    @Test
    void refusesToSaveAnUnknownJobAsFavorite() throws Exception {
        long candidateId = createCandidate("inconnu@example.com");
        given(jobClient.findById(99L)).willThrow(jobNotFound(99L));

        mvc.perform(post("/api/candidates/" + candidateId + "/favorite-jobs/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Job not found with ID: 99"));

        mvc.perform(get("/api/candidates/" + candidateId + "/favorite-jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
