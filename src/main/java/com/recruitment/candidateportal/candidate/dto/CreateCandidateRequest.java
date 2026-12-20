package com.recruitment.candidateportal.candidate.dto;

import com.recruitment.candidateportal.candidate.validation.MaxWords;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class CreateCandidateRequest {

    @NotBlank
    @Size(max = 30)
    private String firstName;

    @NotBlank
    @Size(max = 30)
    private String lastName;

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Pattern(regexp = "[0-9]{10}", message = "Phone number must contain exactly 10 digits")
    private String phone;

    @Size(max = 30)
    private String location;

    @Size(max = 30)
    private String currentTitle;

    @PositiveOrZero
    private Integer yearsOfExperience;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 100) String> skills = new ArrayList<>();

    @MaxWords(400)
    private String summary;
}
