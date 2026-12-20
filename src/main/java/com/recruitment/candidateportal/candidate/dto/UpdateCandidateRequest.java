package com.recruitment.candidateportal.candidate.dto;

import com.recruitment.candidateportal.candidate.validation.MaxWords;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateCandidateRequest {

    @Size(max = 30)
    @Pattern(regexp = ".*\\S.*", message = "First name must not be blank")
    private String firstName;

    @Size(max = 30)
    @Pattern(regexp = ".*\\S.*", message = "Last name must not be blank")
    private String lastName;

    @Email
    @Size(max = 254)
    @Pattern(regexp = ".*\\S.*", message = "Email must not be blank")
    private String email;

    @Pattern(regexp = "[0-9]{10}", message = "Phone number must contain exactly 10 digits")
    private String phone;

    @Size(max = 30)
    private String location;

    @Size(max = 30)
    private String currentTitle;

    @PositiveOrZero
    private Integer yearsOfExperience;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 100) String> skills;

    @MaxWords(400)
    private String summary;
}
