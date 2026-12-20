package com.recruitment.candidateportal.candidate.repository;

import com.recruitment.candidateportal.candidate.model.Candidate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface CandidateRepository extends JpaRepository<Candidate, Long>, JpaSpecificationExecutor<Candidate> {

    boolean existsByEmail(@NotBlank @Email @Size(max = 254) String email);

    boolean existsByEmailAndIdNot(@Email @Size(max = 254) @Pattern(regexp = ".*\\S.*", message = "Email must not be blank") String email, Long id);
}
