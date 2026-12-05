package com.awd.candidat.controller;

import com.awd.candidat.dto.CandidateRequest;
import com.awd.candidat.dto.CandidateResponse;
import com.awd.candidat.dto.JobDTO;
import com.awd.candidat.service.CandidateService;
import feign.FeignException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/candidates")
@Tag(name = "Candidates", description = "Manage candidates and link them to an address")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('admin','user')")
    @Operation(summary = "List all candidates")
    @ApiResponse(responseCode = "200", description = "List of candidates")
    public List<CandidateResponse> findAll() {
        return candidateService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('admin','user')")
    @Operation(summary = "Get a candidate by id")
    @ApiResponse(responseCode = "200", description = "Candidate found")
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidateResponse findById(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id) {
        return candidateService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('admin')")
    @Operation(summary = "Create a candidate", description = "The address is optional and is created together with the candidate.")
    @ApiResponse(responseCode = "201", description = "Candidate created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CandidateRequest request) {
        CandidateResponse created = candidateService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Operation(summary = "Update a candidate",
            description = "Updates the candidate's fields. If an address is given, it updates the current address or creates one.")
    @ApiResponse(responseCode = "200", description = "Candidate updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidateResponse update(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id,
                                    @Valid @RequestBody CandidateRequest request) {
        return candidateService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Operation(summary = "Delete a candidate", description = "Also deletes the candidate's address.")
    @ApiResponse(responseCode = "204", description = "Candidate deleted")
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id) {
        candidateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}/address/{addressId}")
    @Operation(summary = "Assign an existing address to a candidate")
    @ApiResponse(responseCode = "200", description = "Address assigned")
    @ApiResponse(responseCode = "404", description = "Candidate or address not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Address already assigned to another candidate",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidateResponse assignAddress(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id,
                                           @Parameter(description = "Address id", example = "1") @PathVariable Long addressId) {
        return candidateService.assignAddress(id, addressId);
    }

    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}/address")
    @Operation(summary = "Unlink the candidate's address", description = "The address itself is kept.")
    @ApiResponse(responseCode = "200", description = "Address unlinked")
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CandidateResponse removeAddress(@Parameter(description = "Candidate id", example = "1") @PathVariable Long id) {
        return candidateService.removeAddress(id);
    }

    // ---------- Communication synchrone avec Job (OpenFeign) ----------

    @PreAuthorize("hasAnyRole('admin','user')")
    @GetMapping("/jobs")
    @Operation(summary = "List the jobs of the Job microservice",
            description = "Synchronous call to Job through OpenFeign. Nothing is persisted in Candidat.")
    @ApiResponse(responseCode = "200", description = "List of jobs")
    @ApiResponse(responseCode = "502", description = "Job microservice unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<JobDTO> getAllJobs() {
        return candidateService.getJobs();
    }

    @PreAuthorize("hasAnyRole('admin','user')")
    @GetMapping("/jobs/{id}")
    @Operation(summary = "Get a job of the Job microservice by id")
    @ApiResponse(responseCode = "200", description = "Job found")
    @ApiResponse(responseCode = "404", description = "Job not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "502", description = "Job microservice unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public JobDTO getJobById(@Parameter(description = "Job id", example = "1") @PathVariable("id") Long id) {
        return candidateService.getJobById(id);
    }

    @PreAuthorize("hasAnyRole('admin','user')")
    @GetMapping("/{id}/favorite-jobs")
    @Operation(summary = "List the candidate's favorite jobs",
            description = "Each favorite id is resolved through OpenFeign against the Job microservice.")
    @ApiResponse(responseCode = "200", description = "List of favorite jobs")
    @ApiResponse(responseCode = "404", description = "Candidate not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<JobDTO> getFavoriteJobs(@Parameter(description = "Candidate id", example = "1")
                                        @PathVariable("id") Long id) {
        return candidateService.getFavoriteJobs(id);
    }

    @PreAuthorize("hasAnyRole('admin','user')")
    @PostMapping("/{id}/favorite-jobs/{jobId}")
    @Operation(summary = "Save a job as favorite for the candidate",
            description = "The job is checked through OpenFeign before being saved.")
    @ApiResponse(responseCode = "200", description = "Job saved as favorite")
    @ApiResponse(responseCode = "404", description = "Candidate or job not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "502", description = "Job microservice unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<String> saveFavoriteJob(@Parameter(description = "Candidate id", example = "1")
                                                  @PathVariable("id") Long id,
                                                  @Parameter(description = "Job id", example = "2")
                                                  @PathVariable("jobId") Long jobId) {
        try {
            candidateService.getJobById(jobId);
        } catch (FeignException.NotFound ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Job not found with ID: " + jobId);
        }
        candidateService.saveFavoriteJob(id, jobId);
        return ResponseEntity.ok("Job saved as favorite successfully.");
    }
}
