package com.recruitment.candidateportal.candidate.dto;

import lombok.*;

import java.time.Instant;
import java.util.List;


@AllArgsConstructor
@NoArgsConstructor
@Data
public class CandidateResponse {

    private  Long id;
    private  String firstName;
    private  String lastName;
    private  String email;
    private  String phone;
    private  String location;
    private  String currentTitle;
    private  Integer yearsOfExperience;
    private  List<String> skills;
    private  String summary;
    private  Instant createdAt;
    private  Instant updatedAt;
}
