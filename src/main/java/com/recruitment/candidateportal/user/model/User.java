package com.recruitment.candidateportal.user.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @ToString.Exclude
    @Column(name = "password", nullable = false, length = 100)
    private String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

}
