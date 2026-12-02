package br.ufrn.sepa.sige_sepa.integration;

import br.ufrn.sepa.sige_sepa.controller.dto.RequestReservationRequest;
import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.domain.RoomCategory;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import br.ufrn.sepa.sige_sepa.security.JwtTokenProvider;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@Import(ReservationConcurrencyTestConfiguration.class)
class ReservationFlowIntegrationTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 10);
    private static final LocalTime START = LocalTime.of(9, 0);
    private static final LocalTime END = LocalTime.of(10, 0);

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
    private RequesterRepository requesterRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private Requester regularRequester;
    private Requester pendingRequester;
    private Room room;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("TRUNCATE TABLE reservations, requesters, rooms, accounts CASCADE");

        regularRequester = createRequester(
                "Solicitante Regular", RequesterAffiliation.DOCENTE, "regular@example.com");
        pendingRequester = createRequester(
                "Solicitante Pendente", RequesterAffiliation.ESTAGIARIO_4_ANO, "pending@example.com");
        pendingRequester.markAsPending();
        pendingRequester = requesterRepository.save(pendingRequester);
        room = roomRepository.save(Room.create("Sala 1", RoomCategory.ATENDIMENTO));
    }

    private Requester createRequester(String name, RequesterAffiliation affiliation, String email) {
        Account account = accountRepository.save(Account.create(email, "password-hash", Role.REQUESTER));
        return requesterRepository.save(Requester.create(name, affiliation, account));
    }

    @Test
    void requestUsesDefaultDurationAndPersistsInitialStatusAndVersion() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.startTime").value("09:00:00"))
                .andExpect(jsonPath("$.endTime").value("09:50:00"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void requestUsesExplicitEndTime() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, END)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.endTime").value("10:00:00"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void pendingRequesterCanCreatePendingReservation() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(pendingRequester, START, END)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void requestAllowsPendingReservationsButRejectsConflictWithApprovedReservation() throws Exception {
        UUID firstId = request(regularRequester, START, END);
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, END)))
                .andExpect(status().isCreated());

        approve(firstId).andExpect(status().isOk());

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, END)))
                .andExpect(status().isConflict());
    }

    @Test
    void approvalChangesPendingReservationToApproved() throws Exception {
        UUID reservationId = request(regularRequester, START, END);

        approve(reservationId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        org.assertj.core.api.Assertions.assertThat(findReservation(reservationId).getStatus())
                .isEqualTo(ReservationStatus.APPROVED);
    }

    @Test
    void approvalRejectsPendingRequesterWithoutRegularityException() throws Exception {
        UUID reservationId = request(pendingRequester, START, END);

        approve(reservationId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("pendente de regularidade")));

        org.assertj.core.api.Assertions.assertThat(findReservation(reservationId).getStatus())
                .isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void approvalRejectsConflictWithAnotherApprovedReservation() throws Exception {
        UUID firstId = request(regularRequester, START, END);
        UUID secondId = request(regularRequester, START, END);
        approve(firstId).andExpect(status().isOk());

        approve(secondId).andExpect(status().isConflict());

        org.assertj.core.api.Assertions.assertThat(findReservation(secondId).getStatus())
                .isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void rejectionPersistsStatusAndReason() throws Exception {
        UUID reservationId = request(regularRequester, START, END);

        mockMvc.perform(post("/api/reservations/{id}/reject", reservationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Sala indisponível\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.statusReason").value("Sala indisponível"));

        org.assertj.core.api.Assertions.assertThat(findReservation(reservationId).getStatusReason())
                .isEqualTo("Sala indisponível");
    }

    @Test
    void cancelingPendingReservationAllowsNewReservationToBeApproved() throws Exception {
        UUID reservationId = request(regularRequester, START, END);

        cancel(reservationId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));

        UUID replacementId = request(regularRequester, START, END);
        approve(replacementId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void cancelingApprovedReservationReleasesItsTime() throws Exception {
        UUID reservationId = request(regularRequester, START, END);
        approve(reservationId).andExpect(status().isOk());

        cancel(reservationId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));

        UUID replacementId = request(regularRequester, START, END);
        approve(replacementId).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void cannotCancelAlreadyCanceledReservation() throws Exception {
        UUID reservationId = request(regularRequester, START, END);
        cancel(reservationId).andExpect(status().isOk());

        cancel(reservationId).andExpect(status().isConflict());
    }

    @Test
    void cannotCancelRejectedReservation() throws Exception {
        UUID reservationId = request(regularRequester, START, END);
        mockMvc.perform(post("/api/reservations/{id}/reject", reservationId))
                .andExpect(status().isOk());

        cancel(reservationId).andExpect(status().isConflict());
    }

    @Test
    void optimisticLockingFailureIsReturnedAsConflictByGlobalHandler() throws Exception {
        UUID reservationId = request(regularRequester, START, END);

        mockMvc.perform(post("/__test/reservations/{id}/stale-update", reservationId)
                        .header("Authorization", "Bearer "
                                + jwtTokenProvider.issueToken(
                                        regularRequester.getAccount(),
                                        regularRequester.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("atualizada por outra operação")))
                .andExpect(jsonPath("$.message").value(containsString("tente novamente")));
    }

    private String requestJson(Requester requester, LocalTime startTime, LocalTime endTime) throws Exception {
        return objectMapper.writeValueAsString(new RequestReservationRequest(
                requester.getId(),
                requester.getAffiliation(),
                "Pessoa atendida",
                room.getId(),
                DATE,
                startTime,
                endTime));
    }

    private UUID request(Requester requester, LocalTime startTime, LocalTime endTime) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(requester, startTime, endTime)))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText());
    }

    private org.springframework.test.web.servlet.ResultActions approve(UUID reservationId) throws Exception {
        return mockMvc.perform(post("/api/reservations/{id}/approve", reservationId));
    }

    private org.springframework.test.web.servlet.ResultActions cancel(UUID reservationId) throws Exception {
        return mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId));
    }

    private Reservation findReservation(UUID reservationId) {
        return reservationRepository.findById(reservationId).orElseThrow();
    }
}
