package com.recruitment.candidateportal.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank
    @Size(min = 3, max = 50)
    @Pattern(regexp = "[A-Za-z0-9._-]+", message = "Username may contain letters, numbers, dot, underscore, and hyphen")
    private String username;

    @NotBlank
    @Size(min = 12, max = 72, message = "Password must be between 12 and 72 characters")
    private String password;
}
