package com.recruitment.candidateportal;

import org.springframework.boot.SpringApplication;

public class TestCandidatePortalApplication {

    public static void main(String[] args) {
        SpringApplication.from(CandidatePortalApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
