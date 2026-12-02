package br.ufrn.sepa.sige_sepa.integration;

import br.ufrn.sepa.sige_sepa.controller.dto.LoginRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.LoginResponse;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterResponse;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {

    private static final String EMAIL = "ana.silva@example.com";
    private static final String PASSWORD = "senha-local-123";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private RequesterRepository requesterRepository;

    @Autowired
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE reservations, requesters, rooms, accounts CASCADE");
    }

    @Test
    void registerCreatesRequesterAndAccountWithRequiredLink() throws Exception {
        MvcResult result = register(EMAIL)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("REQUESTER"))
                .andReturn();

        RegisterRequesterResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                RegisterRequesterResponse.class);

        var account = accountRepository.findById(response.accountId()).orElseThrow();
        var requester = requesterRepository.findById(response.requesterId()).orElseThrow();
        assertThat(account.getEmail()).isEqualTo(EMAIL);
        assertThat(account.getRole().name()).isEqualTo("REQUESTER");
        assertThat(requester.getAccount().getId()).isEqualTo(account.getId());
        assertThat(accountRepository.findByEmail(EMAIL)).isPresent();
    }

    @Test
    void registrationRejectsDuplicateEmail() throws Exception {
        register(EMAIL).andExpect(status().isCreated());

        register(EMAIL)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Já existe uma conta cadastrada com este e-mail."));
    }

    @Test
    void loginReturnsJwtWithAccountRoleAndRequesterClaims() throws Exception {
        register(EMAIL).andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(EMAIL, PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();

        LoginResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                LoginResponse.class);
        Jwt jwt = jwtDecoder.decode(response.token());

        assertThat(jwt.getClaimAsString("role")).isEqualTo("REQUESTER");
        assertThat(jwt.getClaimAsString("accountId")).isEqualTo(response.accountId().toString());
        assertThat(jwt.getClaimAsString("requesterId")).isEqualTo(response.requesterId().toString());
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownEmail() throws Exception {
        register(EMAIL).andExpect(status().isCreated());

        login(EMAIL, "senha-incorreta").andExpect(status().isUnauthorized());
        login("inexistente@example.com", PASSWORD).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions register(String email) throws Exception {
        RegisterRequesterRequest request = new RegisterRequesterRequest(
                "Ana Silva",
                email,
                PASSWORD,
                RequesterAffiliation.DOCENTE);
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, password))));
    }
}
