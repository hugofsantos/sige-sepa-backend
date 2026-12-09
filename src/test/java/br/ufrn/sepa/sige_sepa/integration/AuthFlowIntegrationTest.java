package br.ufrn.sepa.sige_sepa.integration;

import br.ufrn.sepa.sige_sepa.controller.dto.LoginRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.LoginResponse;
import br.ufrn.sepa.sige_sepa.controller.dto.CreateStaffAccountRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterResponse;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.usecase.EnsureInitialAdminAccountUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private static final String INITIAL_ADMIN_EMAIL = "bootstrap-admin@example.com";
    private static final String INITIAL_ADMIN_PASSWORD = "bootstrap-password-123";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.initial-admin.email", () -> INITIAL_ADMIN_EMAIL);
        registry.add("app.initial-admin.password", () -> INITIAL_ADMIN_PASSWORD);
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

    @Autowired
    private EnsureInitialAdminAccountUseCase ensureInitialAdminAccountUseCase;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE reservations, requesters CASCADE");
        jdbcTemplate.update("DELETE FROM accounts WHERE email <> ?", INITIAL_ADMIN_EMAIL);
    }

    @Test
    void flywaySeedsTheInitialRooms() {
        assertThat(jdbcTemplate.queryForList("SELECT name FROM rooms", String.class))
                .containsExactlyInAnyOrder(
                        "SALA INFANTIL 1",
                        "SALA INFANTIL 2",
                        "SALA ADULTA 1",
                        "SALA ADULTA 2",
                        "SALA ADULTA 3",
                        "SALA ADULTA 4",
                        "SALA ADULTA 5",
                        "SALA ADULTA 6",
                        "SALA ADULTA 7",
                        "SALA ADULTA 8",
                        "SALA ADULTA 9",
                        "SALA COLETIVA 1",
                        "SALA COLETIVA 2",
                        "SALA COLETIVA 3",
                        "SALA COLETIVA 4",
                        "SALA COLETIVA 5");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM rooms", Integer.class))
                .isEqualTo(16);
    }

    @Test
    void initialAdminIsProvisionedAtStartupAndRemainsIdempotent() {
        var account = accountRepository.findByEmail(INITIAL_ADMIN_EMAIL).orElseThrow();

        assertThat(account.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches(INITIAL_ADMIN_PASSWORD, account.getPasswordHash())).isTrue();
        assertThat(ensureInitialAdminAccountUseCase.execute(INITIAL_ADMIN_EMAIL, INITIAL_ADMIN_PASSWORD))
                .isFalse();
        assertThat(accountRepository.count()).isEqualTo(1);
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

    @Test
    void adminCanCreateReceptionistAndRegistrarAccountsThatCanLogin() throws Exception {
        String adminToken = loginToken(INITIAL_ADMIN_EMAIL, INITIAL_ADMIN_PASSWORD);

        for (Role role : new Role[]{Role.RECEPTIONIST, Role.REGISTRAR}) {
            String email = role.name().toLowerCase() + "@example.com";
            CreateStaffAccountRequest request = new CreateStaffAccountRequest(email, PASSWORD, role);

            mockMvc.perform(post("/api/admin/accounts")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.role").value(role.name()))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());

            MvcResult loginResult = login(email, PASSWORD)
                    .andExpect(status().isOk())
                    .andReturn();
            LoginResponse response = objectMapper.readValue(
                    loginResult.getResponse().getContentAsString(),
                    LoginResponse.class);
            assertThat(response.role()).isEqualTo(role.name());
            assertThat(response.requesterId()).isNull();
            assertThat(jwtDecoder.decode(response.token()).getClaimAsString("role")).isEqualTo(role.name());
            assertThat(passwordEncoder.matches(
                    PASSWORD,
                    accountRepository.findByEmail(email).orElseThrow().getPasswordHash())).isTrue();
        }
    }

    @Test
    void adminAccountCreationRejectsDuplicateEmailAndUnsupportedRoles() throws Exception {
        String token = loginToken(INITIAL_ADMIN_EMAIL, INITIAL_ADMIN_PASSWORD);
        CreateStaffAccountRequest receptionist = new CreateStaffAccountRequest(
                "reception@example.com", PASSWORD, Role.RECEPTIONIST);

        createStaffAccount(token, receptionist).andExpect(status().isCreated());
        createStaffAccount(token, receptionist).andExpect(status().isConflict());
        createStaffAccount(token, new CreateStaffAccountRequest(
                "requester-role@example.com", PASSWORD, Role.REQUESTER))
                .andExpect(status().isBadRequest());
        createStaffAccount(token, new CreateStaffAccountRequest(
                "admin-role@example.com", PASSWORD, Role.ADMIN))
                .andExpect(status().isBadRequest());
        createStaffAccount(token, new CreateStaffAccountRequest(
                "bad-password@example.com", "short", Role.REGISTRAR))
                .andExpect(status().isBadRequest());
        createStaffAccount(token, new CreateStaffAccountRequest(
                "not-an-email", PASSWORD, Role.REGISTRAR))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdminCanCreateStaffAccounts() throws Exception {
        register(EMAIL).andExpect(status().isCreated());
        String requesterToken = loginToken(EMAIL, PASSWORD);
        String adminToken = loginToken(INITIAL_ADMIN_EMAIL, INITIAL_ADMIN_PASSWORD);

        CreateStaffAccountRequest receptionist = new CreateStaffAccountRequest(
                "reception@example.com", PASSWORD, Role.RECEPTIONIST);
        CreateStaffAccountRequest registrar = new CreateStaffAccountRequest(
                "registrar@example.com", PASSWORD, Role.REGISTRAR);
        createStaffAccount(adminToken, receptionist).andExpect(status().isCreated());
        createStaffAccount(adminToken, registrar).andExpect(status().isCreated());

        createStaffAccount(requesterToken, receptionist).andExpect(status().isForbidden());
        createStaffAccount(loginToken("reception@example.com", PASSWORD), receptionist)
                .andExpect(status().isForbidden());
        createStaffAccount(loginToken("registrar@example.com", PASSWORD), receptionist)
                .andExpect(status().isForbidden());
        createStaffAccount(null, receptionist).andExpect(status().isUnauthorized());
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

    private String loginToken(String email, String password) throws Exception {
        MvcResult result = login(email, password).andExpect(status().isOk()).andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), LoginResponse.class).token();
    }

    private org.springframework.test.web.servlet.ResultActions createStaffAccount(
            String token, CreateStaffAccountRequest request) throws Exception {
        var builder = post("/api/admin/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(builder);
    }
}
