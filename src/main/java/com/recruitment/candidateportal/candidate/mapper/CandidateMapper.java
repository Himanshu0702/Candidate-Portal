package com.recruitment.candidateportal.candidate.mapper;

import com.recruitment.candidateportal.candidate.dto.CandidateResponse;
import com.recruitment.candidateportal.candidate.model.Candidate;

public class CandidateMapper {

    public static CandidateResponse toResponse(Candidate candidate) {
        CandidateResponse response = new CandidateResponse();
        response.setId(candidate.getId());
        response.setFirstName(candidate.getFirstName());
        response.setLastName(candidate.getLastName());
        response.setEmail(candidate.getEmail());
        response.setPhone(candidate.getPhone());
        response.setLocation(candidate.getLocation());
        response.setCurrentTitle(candidate.getCurrentTitle());
        response.setYearsOfExperience(candidate.getYearsOfExperience());
        response.setSkills(candidate.getSkills());
        response.setSummary(candidate.getSummary());
        response.setCreatedAt(candidate.getCreatedAt());
        response.setUpdatedAt(candidate.getUpdatedAt());
        return response;
    }
}
