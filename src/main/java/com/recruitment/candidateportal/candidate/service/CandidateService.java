package com.recruitment.candidateportal.candidate.service;

import com.recruitment.candidateportal.candidate.dto.CreateCandidateRequest;
import com.recruitment.candidateportal.candidate.dto.UpdateCandidateRequest;
import com.recruitment.candidateportal.candidate.model.Candidate;
import com.recruitment.candidateportal.candidate.repository.CandidateRepository;
import com.recruitment.candidateportal.exception.CandidateNotFoundException;
import com.recruitment.candidateportal.exception.EmailAlreadyExistsException;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;

@Service
public class CandidateService {

    CandidateRepository candidateRepository;

    public CandidateService(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    public Candidate createCandidate(CreateCandidateRequest createCandidateRequest) {

        boolean isEmailExist = candidateRepository.existsByEmail(createCandidateRequest.getEmail());
        if (isEmailExist) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        Candidate candidate = new Candidate();
        candidate.setFirstName(createCandidateRequest.getFirstName());
        candidate.setLastName(createCandidateRequest.getLastName());
        candidate.setEmail(createCandidateRequest.getEmail());
        candidate.setPhone(createCandidateRequest.getPhone());
        candidate.setLocation(createCandidateRequest.getLocation());
        candidate.setCurrentTitle(createCandidateRequest.getCurrentTitle());
        candidate.setYearsOfExperience(createCandidateRequest.getYearsOfExperience());
        candidate.setSkills(createCandidateRequest.getSkills());
        candidate.setSummary(createCandidateRequest.getSummary());

        return candidateRepository.save(candidate);
    }

    @Transactional(readOnly = true)
    public Candidate getCandidate(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException("Candidate not found"));
    }

    @Transactional(readOnly = true)
    public Page<Candidate> searchCandidates(String query, String location, String currentTitle,
                                            Integer minExperience, Integer maxExperience, String skill,
                                            Pageable pageable) {
        Specification<Candidate> specification = (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(query)) {
                String term = contains(query);
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), term),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("lastName")), term),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), term),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("currentTitle")), term),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("location")), term)));
            }
            if (hasText(location)) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("location")), contains(location)));
            }
            if (hasText(currentTitle)) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("currentTitle")), contains(currentTitle)));
            }
            if (minExperience != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("yearsOfExperience"), minExperience));
            }
            if (maxExperience != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("yearsOfExperience"), maxExperience));
            }
            if (hasText(skill)) {
                Join<Candidate, String> skills = root.join("skills", JoinType.INNER);
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(skills), skill.trim().toLowerCase()));
                criteriaQuery.distinct(true);
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };

        return candidateRepository.findAll(specification, pageable);
    }

    @Transactional
    public Candidate updateCandidate(Long id, UpdateCandidateRequest updateCandidateRequest) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException("Candidate not found"));

        if(updateCandidateRequest.getFirstName() != null) {
            candidate.setFirstName(updateCandidateRequest.getFirstName());
        }
        if(updateCandidateRequest.getLastName() != null) {
            candidate.setLastName(updateCandidateRequest.getLastName());
        }
        if(updateCandidateRequest.getEmail() != null) {
            boolean isEmailExist = candidateRepository.existsByEmailAndIdNot(updateCandidateRequest.getEmail(), id);
            if (isEmailExist) {
                throw new EmailAlreadyExistsException("Email already exists");
            }
            candidate.setEmail(updateCandidateRequest.getEmail());
        }
        if(updateCandidateRequest.getPhone() != null) {
            candidate.setPhone(updateCandidateRequest.getPhone());
        }
        if(updateCandidateRequest.getLocation() != null) {
            candidate.setLocation(updateCandidateRequest.getLocation());
        }
        if(updateCandidateRequest.getCurrentTitle() != null) {
            candidate.setCurrentTitle(updateCandidateRequest.getCurrentTitle());
        }
        if(updateCandidateRequest.getYearsOfExperience() != null) {
            candidate.setYearsOfExperience(updateCandidateRequest.getYearsOfExperience());
        }
        if(updateCandidateRequest.getSkills() != null) {
            candidate.setSkills(updateCandidateRequest.getSkills());
        }
        if(updateCandidateRequest.getSummary() != null) {
            candidate.setSummary(updateCandidateRequest.getSummary());
        }
        return candidateRepository.save(candidate);
    }

    @Transactional
    public void deleteCandidate(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException("Candidate not found"));
        candidateRepository.delete(candidate);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String contains(String value) {
        return "%" + value.trim().toLowerCase() + "%";
    }
}
