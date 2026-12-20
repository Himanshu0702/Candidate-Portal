package com.recruitment.candidateportal.candidate.controller;

import com.recruitment.candidateportal.candidate.dto.CandidateResponse;
import com.recruitment.candidateportal.candidate.dto.CreateCandidateRequest;
import com.recruitment.candidateportal.candidate.dto.UpdateCandidateRequest;
import com.recruitment.candidateportal.candidate.mapper.CandidateMapper;
import com.recruitment.candidateportal.candidate.model.Candidate;
import com.recruitment.candidateportal.candidate.service.CandidateService;
import com.recruitment.candidateportal.exception.InvalidSearchCriteriaException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static com.recruitment.candidateportal.candidate.mapper.CandidateMapper.toResponse;

@RestController
@Validated
@RequestMapping("/api/candidates")
public class CandidateController {

    CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @PostMapping
    public ResponseEntity<CandidateResponse> createCandidate(@Valid @RequestBody CreateCandidateRequest createCandidateRequest) {
        Candidate candidate = candidateService.createCandidate(createCandidateRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(candidate));
    }

    @GetMapping
    public Page<CandidateResponse> searchCandidates(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String currentTitle,
            @RequestParam(required = false) @Min(0) Integer minExperience,
            @RequestParam(required = false) @Min(0) Integer maxExperience,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "newest") String sort) {
        if (minExperience != null && maxExperience != null && minExperience > maxExperience) {
            throw new InvalidSearchCriteriaException("minExperience must be less than or equal to maxExperience");
        }

        Sort ordering = switch (sort.trim().toLowerCase()) {
            case "newest" -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            case "name" -> Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName"), Sort.Order.asc("id"));
            case "updated" -> Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id"));
            default -> throw new InvalidSearchCriteriaException("sort must be one of: newest, name, updated");
        };

        return candidateService.searchCandidates(query, location, currentTitle, minExperience, maxExperience, skill,
                        PageRequest.of(page, size, ordering))
                .map(CandidateMapper::toResponse);
    }

    @GetMapping("/{id}")
    public CandidateResponse getCandidate(@PathVariable Long id) {
        return toResponse(candidateService.getCandidate(id));
    }

    @PatchMapping("/{id}")
    public CandidateResponse updateCandidate(@PathVariable Long id,
                                             @Valid @RequestBody UpdateCandidateRequest request) {
        return toResponse(candidateService.updateCandidate(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCandidate(@PathVariable Long id) {
        candidateService.deleteCandidate(id);
        return ResponseEntity.noContent().build();
    }
}
