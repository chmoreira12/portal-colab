package com.portalcolab.identity;

import com.portalcolab.identity.entity.Account;
import com.portalcolab.identity.entity.Role;
import com.portalcolab.identity.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class IdentityApplicationTest {
    @Container static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void persistsAccountWithNormalizedEmail() {
        UUID id = UUID.randomUUID();
        accounts.saveAndFlush(new Account(id, " TEST@example.com ", "test-hash", Role.COLLABORATOR));
        assertThat(accounts.findByEmail("test@example.com")).isPresent()
            .get().extracting(Account::getId).isEqualTo(id);
    }
    @Test
    void loginAndMandatoryPasswordChange() throws Exception {
        String email = "login-" + UUID.randomUUID() + "@example.com";
        accounts.saveAndFlush(new Account(UUID.randomUUID(), email, encoder.encode("temporary-password"), Role.MANAGER));
        var result = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
            .contentType("application/json").content(json.writeValueAsString(java.util.Map.of("email", email, "password", "temporary-password"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.passwordChangeRequired").value(true)).andReturn();
        String token = json.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
        String body = json.writeValueAsString(java.util.Map.of("currentPassword","temporary-password","newPassword","new-secure-password"));
        var changed = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/change-password")
            .header("Authorization", "Bearer " + token).contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.passwordChangeRequired").value(false)).andReturn();
        String accessToken = json.readTree(changed.getResponse().getContentAsString()).get("accessToken").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.role").value("MANAGER"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/change-password")
            .header("Authorization", "Bearer " + token).contentType("application/json").content(body))
            .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
            .contentType("application/json").content(json.writeValueAsString(java.util.Map.of("email", email, "password", "temporary-password"))))
            .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
            .contentType("application/json").content(json.writeValueAsString(java.util.Map.of("email", email, "password", "new-secure-password"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.passwordChangeRequired").value(false));
    }

    @Test
    void passwordChangeRequiresAuthentication() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/change-password")
            .contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
    }
}
