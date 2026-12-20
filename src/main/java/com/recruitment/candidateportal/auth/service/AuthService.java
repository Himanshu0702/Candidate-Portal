package com.recruitment.candidateportal.auth.service;

import com.recruitment.candidateportal.auth.dto.AuthResponse;
import com.recruitment.candidateportal.auth.dto.LoginRequest;
import com.recruitment.candidateportal.auth.dto.RegisterRequest;
import com.recruitment.candidateportal.auth.security.JwtUtil;
import com.recruitment.candidateportal.auth.util.PasswordHasher;
import com.recruitment.candidateportal.user.model.User;
import com.recruitment.candidateportal.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final JwtUtil jwtUtil;

    @Value("${security.jwt.expiration:PT15M}")
    private java.time.Duration tokenExpiration;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = normalizeUsername(request.getUsername());
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already registered");
        }

        User user = new User(username, passwordHasher.hashPassword(request.getPassword()));
        User savedUser = userRepository.save(user);
        return createAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        String username = normalizeUsername(request.getUsername());
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!passwordHasher.checkPassword(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(User user) {
        String accessToken = jwtUtil.generateToken(user.getUsername(), tokenExpiration);
        return new AuthResponse(user.getId(), user.getUsername(), accessToken, "Bearer", jwtUtil.extractExpiration(accessToken));
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
