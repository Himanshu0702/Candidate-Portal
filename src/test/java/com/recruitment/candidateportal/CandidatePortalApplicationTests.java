package com.recruitment.candidateportal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "security.jwt.secret=dGVzdC1qd3Qtc2VjcmV0LXNoYXJlZC1rZXktMzItYnl0ZXM=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CandidatePortalApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void registerLoginAndDuplicateUsernameAreHandled() throws Exception {
        String username = unique("auth");
        String registerBody = "{\"username\":\"" + username + "\",\"password\":\"SecureTestPass123!\"}";

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType", is("Bearer")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"" + username + "\",\"password\":\"WrongPassword123!\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(registerBody))
                .andExpect(status().isConflict());
    }

    @Test
    void candidateCrudRequiresAuthenticationAndReturnsExpectedStatuses() throws Exception {
        String token = registerAndGetToken();
        String email = unique("candidate") + "@example.com";
        String candidateBody = candidateJson("Mira", "Shah", email, "Pune", "Java", 5);

        mockMvc.perform(get("/api/candidates"))
                .andExpect(status().isUnauthorized());

        MvcResult created = mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(candidateBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(email)))
                .andReturn();
        String id = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.id").toString();

        mockMvc.perform(get("/api/candidates/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName", is("Mira")))
                .andExpect(jsonPath("$.skills", hasSize(1)));

        mockMvc.perform(patch("/api/candidates/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"firstName\":\"Mina\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName", is("Mina")));

        mockMvc.perform(delete("/api/candidates/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/candidates/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchCombinesTextSkillLocationTitleAndExperienceFilters() throws Exception {
        String token = registerAndGetToken();
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(candidateJson("Devon", "Reed", unique("match") + "@example.com", "London", "Java", 5)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(candidateJson("Devon", "Reed", unique("other") + "@example.com", "London", "Python", 5)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .param("query", "DEV")
                        .param("location", "lond")
                        .param("currentTitle", "engineer")
                        .param("skill", "java")
                        .param("minExperience", "4")
                        .param("maxExperience", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].skills[0]", is("Java")));
    }

    @Test
    void candidateSortOptionsAreAppliedAndUnknownSortIsRejected() throws Exception {
        String token = registerAndGetToken();
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(candidateJson("ZSortProbe", "Zulu", unique("zulu") + "@example.com", "Pune", "Java", 3)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(candidateJson("ASortProbe", "Alpha", unique("alpha") + "@example.com", "Delhi", "Java", 5)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/candidates").header("Authorization", "Bearer " + token)
                        .param("sort", "name").param("query", "SortProbe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].lastName", is("Alpha")))
                .andExpect(jsonPath("$.content[1].lastName", is("Zulu")));

        mockMvc.perform(get("/api/candidates").header("Authorization", "Bearer " + token)
                        .param("sort", "newest").param("query", "SortProbe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(2)));
        mockMvc.perform(get("/api/candidates").header("Authorization", "Bearer " + token)
                        .param("sort", "updated").param("query", "SortProbe"))
                .andExpect(jsonPath("$.totalElements", is(2)));
        mockMvc.perform(get("/api/candidates").header("Authorization", "Bearer " + token).param("sort", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidCandidateAndMalformedJsonReturnBadRequest() throws Exception {
        String token = registerAndGetToken();
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"firstName\":\"Bad\",\"lastName\":\"Input\",\"email\":\"bad\",\"phone\":\"123\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateCandidateEmailReturnsConflict() throws Exception {
        String token = registerAndGetToken();
        String email = unique("duplicate") + "@example.com";
        String body = candidateJson("Alex", "Lee", email, "Delhi", "Java", 3);
        mockMvc.perform(post("/api/candidates").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/candidates").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(body))
                .andExpect(status().isConflict());
    }

    private String registerAndGetToken() throws Exception {
        String body = "{\"username\":\"" + unique("test") + "\",\"password\":\"SecureTestPass123!\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private String candidateJson(String firstName, String lastName, String email, String location, String skill, int experience) {
        return """
                {"firstName":"%s","lastName":"%s","email":"%s","phone":"1234567890",
                 "location":"%s","currentTitle":"Software Engineer","yearsOfExperience":%d,
                 "skills":["%s"],"summary":"Experienced engineer"}
                """.formatted(firstName, lastName, email, location, experience, skill);
    }

    private String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
