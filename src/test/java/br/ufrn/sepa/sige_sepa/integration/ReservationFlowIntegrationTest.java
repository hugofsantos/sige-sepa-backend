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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    private Requester otherRequester;
    private Room room;
    private Account receptionistAccount;
    private Account registrarAccount;
    private Account adminAccount;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("TRUNCATE TABLE reservations, requesters, rooms, accounts CASCADE");

        regularRequester = createRequester(
                "Solicitante Regular", RequesterAffiliation.DOCENTE, "regular@example.com");
        pendingRequester = createRequester(
                "Solicitante Pendente", RequesterAffiliation.ESTAGIARIO_4_ANO, "pending@example.com");
        pendingRequester.markAsPending();
        pendingRequester = requesterRepository.save(pendingRequester);
        otherRequester = createRequester(
                "Outro Solicitante", RequesterAffiliation.EXTENSIONISTA, "other@example.com");
        receptionistAccount = accountRepository.save(
                Account.create("receptionist@example.com", "password-hash", Role.RECEPTIONIST));
        registrarAccount = accountRepository.save(
                Account.create("registrar@example.com", "password-hash", Role.REGISTRAR));
        adminAccount = accountRepository.save(
                Account.create("admin@example.com", "password-hash", Role.ADMIN));
        room = roomRepository.save(Room.create("Sala 1", RoomCategory.ADULTA));
    }

    private Requester createRequester(String name, RequesterAffiliation affiliation, String email) {
        Account account = accountRepository.save(Account.create(email, "password-hash", Role.REQUESTER));
        return requesterRepository.save(Requester.create(name, affiliation, account));
    }

    @Test
    void requestUsesDefaultDurationAndPersistsInitialStatusAndVersion() throws Exception {
        mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(regularRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.startTime").value("09:00:00"))
                .andExpect(jsonPath("$.endTime").value("09:50:00"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.exceptionObservation").value(nullValue()));
    }

    @Test
    void requestUsesExplicitEndTime() throws Exception {
        mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(regularRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, END)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.endTime").value("10:00:00"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void pendingRequesterCanCreatePendingReservation() throws Exception {
        mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(pendingRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(pendingRequester, START, END)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void requestUsesRequesterFromJwtInsteadOfRequesterIdInBody() throws Exception {
        String forgedBody = requestJson(regularRequester, START, END)
                .replaceFirst("\\{", "{\"requesterId\":\"" + otherRequester.getId() + "\",");

        MvcResult result = mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(regularRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forgedBody))
                .andExpect(status().isCreated())
                .andReturn();

        org.assertj.core.api.Assertions.assertThat(objectMapper.readTree(
                        result.getResponse().getContentAsString()).get("requesterId").asText())
                .isEqualTo(regularRequester.getId().toString());
    }

    @Test
    void requestAllowsPendingReservationsButRejectsConflictWithApprovedReservation() throws Exception {
        UUID firstId = request(regularRequester, START, END);
        mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(regularRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(regularRequester, START, END)))
                .andExpect(status().isCreated());

        approve(firstId).andExpect(status().isOk());

        mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(regularRequester))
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
                        .header("Authorization", receptionistAuthorization())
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
        mockMvc.perform(post("/api/reservations/{id}/reject", reservationId)
                        .header("Authorization", receptionistAuthorization()))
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

    @Test
    void requesterAndReceptionistEndpointsRejectWrongRoles() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", accountAuthorization(adminAccount)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/reservations/my")
                        .header("Authorization", receptionistAuthorization()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/reservations/{id}/approve", UUID.randomUUID())
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rooms/{roomId}/availability", room.getId())
                        .header("Authorization", "Bearer "
                                + jwtTokenProvider.issueToken(registrarAccount, null))
                        .param("date", DATE.toString())
                        .param("startTime", "09:00"))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionistReservationSearchSupportsTextAndExistingFilters() throws Exception {
        regularRequester.markAsPending();
        regularRequester.grantException("Exceção visível à recepção");
        regularRequester = requesterRepository.save(regularRequester);

        UUID matchingReservation = request(
                regularRequester, START, END, "Maria da Silva");
        request(otherRequester, LocalTime.of(10, 0), LocalTime.of(11, 0), "João Pereira");
        request(pendingRequester, LocalTime.of(11, 0), LocalTime.NOON, "Mariana Souza");

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", receptionistAuthorization())
                        .param("requesterName", "REGULAR")
                        .param("attendedPerson", "mArIa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", equalTo(matchingReservation.toString())))
                .andExpect(jsonPath("$[0].exceptionObservation")
                        .value("Exceção visível à recepção"));

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", receptionistAuthorization())
                        .param("date", DATE.toString())
                        .param("roomId", room.getId().toString())
                        .param("status", "PENDING")
                        .param("requesterName", " regular ")
                        .param("attendedPerson", "SILVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", equalTo(matchingReservation.toString())));

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", receptionistAuthorization())
                        .param("date", DATE.toString())
                        .param("roomId", room.getId().toString())
                        .param("status", "PENDING")
                        .param("requesterName", "  ")
                        .param("attendedPerson", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void requesterMyReservationsOnlyIncludesItsOwnReservations() throws Exception {
        UUID ownReservationId = request(regularRequester, START, END);
        request(otherRequester, START, END);

        mockMvc.perform(get("/api/reservations/my")
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", equalTo(ownReservationId.toString())))
                .andExpect(jsonPath("$[0].requesterId", equalTo(regularRequester.getId().toString())));
    }

    @Test
    void requesterCannotCancelAnotherRequestersReservationButReceptionistCan() throws Exception {
        UUID reservationId = request(otherRequester, START, END);

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId)
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        org.assertj.core.api.Assertions.assertThat(findReservation(reservationId).getStatus())
                .isEqualTo(ReservationStatus.PENDING);

        cancelAsReceptionist(reservationId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));
    }

    @Test
    void exceptionObservationIsVisibleToReceptionistButHiddenFromRequester() throws Exception {
        regularRequester.markAsPending();
        regularRequester.grantException("Liberado para teste interno");
        regularRequester = requesterRepository.save(regularRequester);
        request(regularRequester, START, END);

        mockMvc.perform(get("/api/reservations/my")
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exceptionObservation").value(nullValue()));

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", receptionistAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exceptionObservation")
                        .value("Liberado para teste interno"));
    }

    @Test
    void availabilityRequiresAllowedRoleAndReturnsOnlyConflictTimeRanges() throws Exception {
        UUID reservationId = request(regularRequester, START, END);
        approve(reservationId).andExpect(status().isOk());

        mockMvc.perform(get("/api/rooms/{roomId}/availability", room.getId())
                        .header("Authorization", requesterAuthorization(otherRequester))
                        .param("date", DATE.toString())
                        .param("startTime", "09:00")
                        .param("endTime", "10:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conflicts", hasSize(1)))
                .andExpect(jsonPath("$.conflicts[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$.conflicts[0].requesterId").doesNotExist())
                .andExpect(jsonPath("$.conflicts[0].attendedPerson").doesNotExist())
                .andExpect(jsonPath("$.conflicts[0].exceptionObservation").doesNotExist());

        mockMvc.perform(get("/api/rooms/{roomId}/availability", room.getId())
                        .header("Authorization", receptionistAuthorization())
                        .param("date", DATE.toString())
                        .param("startTime", "09:00"))
                .andExpect(status().isOk());
    }

    @Test
    void registrarCanChangeRequesterRegularityAndChangesClearPreviousException() throws Exception {
        pendingRequester.grantException("Exceção anterior");
        pendingRequester = requesterRepository.save(pendingRequester);

        mockMvc.perform(post("/api/requesters/{id}/regularity/pending", pendingRequester.getId())
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularityStatus").value("PENDENTE"))
                .andExpect(jsonPath("$.regularityException").value(false))
                .andExpect(jsonPath("$.exceptionObservation").value(nullValue()));

        mockMvc.perform(post("/api/requesters/{id}/regularity/regular", pendingRequester.getId())
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularityStatus").value("REGULAR"))
                .andExpect(jsonPath("$.regularityException").value(false))
                .andExpect(jsonPath("$.exceptionObservation").value(nullValue()));

        org.assertj.core.api.Assertions.assertThat(
                        requesterRepository.findById(pendingRequester.getId()).orElseThrow()
                                .getRegularityStatus())
                .isEqualTo(br.ufrn.sepa.sige_sepa.domain.RegularityStatus.REGULAR);
    }

    @Test
    void receptionistAndRegistrarCanGrantExceptionOnlyToPendingRequesterWithValidObservation() throws Exception {
        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", pendingRequester.getId())
                        .header("Authorization", receptionistAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Liberado para teste\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularityStatus").value("PENDENTE"))
                .andExpect(jsonPath("$.regularityException").value(true))
                .andExpect(jsonPath("$.exceptionObservation").value("Liberado para teste"));

        otherRequester.markAsPending();
        otherRequester = requesterRepository.save(otherRequester);
        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", otherRequester.getId())
                        .header("Authorization", accountAuthorization(registrarAccount))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Liberado pelo registro\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularityStatus").value("PENDENTE"))
                .andExpect(jsonPath("$.regularityException").value(true))
                .andExpect(jsonPath("$.exceptionObservation").value("Liberado pelo registro"));

        org.assertj.core.api.Assertions.assertThat(
                        requesterRepository.findById(otherRequester.getId()).orElseThrow()
                                .getExceptionObservation())
                .isEqualTo("Liberado pelo registro");

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", regularRequester.getId())
                        .header("Authorization", receptionistAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Não deve ser concedida\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", otherRequester.getId())
                        .header("Authorization", receptionistAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", otherRequester.getId())
                        .header("Authorization", receptionistAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void regularityEndpointsRejectUnauthorizedRoles() throws Exception {
        mockMvc.perform(post("/api/requesters/{id}/regularity/regular", regularRequester.getId())
                        .header("Authorization", receptionistAuthorization()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/requesters/{id}/regularity/pending", regularRequester.getId())
                        .header("Authorization", receptionistAuthorization()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/requesters/{id}/regularity/regular", regularRequester.getId())
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/requesters/{id}/regularity/pending", regularRequester.getId())
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", pendingRequester.getId())
                        .header("Authorization", requesterAuthorization(regularRequester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Liberado\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", pendingRequester.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Liberado\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void regularityUseCasesReturnNotFoundForUnknownRequester() throws Exception {
        UUID missingRequesterId = UUID.randomUUID();

        mockMvc.perform(post("/api/requesters/{id}/regularity/regular", missingRequesterId)
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/requesters/{id}/regularity/pending", missingRequesterId)
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/requesters/{id}/regularity/exception", missingRequesterId)
                        .header("Authorization", receptionistAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Liberado\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void receptionistCanCreateRoomsInAllNewCategories() throws Exception {
        createRoom("Sala Infantil", "INFANTIL")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("INFANTIL"));
        createRoom("Sala Adulta", "ADULTA")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("ADULTA"));
        createRoom("Sala Coletiva", "COLETIVA")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("COLETIVA"));
    }

    @Test
    void roomCreationRejectsInvalidFields() throws Exception {
        createRoom("", "ADULTA").andExpect(status().isBadRequest());
        createRoom("Sala sem categoria", null).andExpect(status().isBadRequest());
        createRoom("x".repeat(101), "INFANTIL").andExpect(status().isBadRequest());
    }

    @Test
    void roomNamesAreUniqueIgnoringCaseAndSurroundingSpaces() throws Exception {
        createRoom("Sala Infantil", "INFANTIL").andExpect(status().isCreated());

        createRoom("  sala infantil  ", "ADULTA")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Já existe uma sala cadastrada com esse nome."));
    }

    @Test
    void onlyReceptionistCanCreateRooms() throws Exception {
        createRoomAs(requesterAuthorization(regularRequester), "Sala de solicitante", "INFANTIL")
                .andExpect(status().isForbidden());
        createRoomAs(accountAuthorization(registrarAccount), "Sala de registrador", "ADULTA")
                .andExpect(status().isForbidden());
    }

    @Test
    void roomListIsSortedAndAvailableToEveryAuthenticatedRole() throws Exception {
        createRoom("Zeta", "COLETIVA").andExpect(status().isCreated());
        createRoom("Alfa", "INFANTIL").andExpect(status().isCreated());

        mockMvc.perform(get("/api/rooms")
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Alfa"))
                .andExpect(jsonPath("$[1].name").value("Sala 1"))
                .andExpect(jsonPath("$[2].name").value("Zeta"));

        mockMvc.perform(get("/api/rooms")
                        .header("Authorization", receptionistAuthorization()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/rooms")
                        .header("Authorization", accountAuthorization(registrarAccount)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requesterListIsRestrictedAndFiltersForReceptionistAndRegistrar() throws Exception {
        pendingRequester.grantException("Observação sigilosa");
        pendingRequester = requesterRepository.save(pendingRequester);

        mockMvc.perform(get("/api/requesters")
                        .header("Authorization", receptionistAuthorization())
                        .param("search", "Pendente")
                        .param("regularityStatus", "PENDENTE")
                        .param("affiliation", "ESTAGIARIO_4_ANO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Solicitante Pendente"))
                .andExpect(jsonPath("$[0].affiliation").value("ESTAGIARIO_4_ANO"))
                .andExpect(jsonPath("$[0].regularityStatus").value("PENDENTE"))
                .andExpect(jsonPath("$[0].exceptionObservation").value("Observação sigilosa"));

        mockMvc.perform(get("/api/requesters")
                        .header("Authorization", accountAuthorization(registrarAccount))
                        .param("search", "pending@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("pending@example.com"))
                .andExpect(jsonPath("$[0].exceptionObservation").value("Observação sigilosa"));

        mockMvc.perform(get("/api/requesters")
                        .header("Authorization", requesterAuthorization(regularRequester)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requesters"))
                .andExpect(status().isUnauthorized());
    }

    private String requestJson(Requester requester, LocalTime startTime, LocalTime endTime) throws Exception {
        return requestJson(requester, startTime, endTime, "Pessoa atendida");
    }

    private String requestJson(
            Requester requester, LocalTime startTime, LocalTime endTime, String attendedPerson) throws Exception {
        return objectMapper.writeValueAsString(new RequestReservationRequest(
                attendedPerson,
                room.getId(),
                DATE,
                startTime,
                endTime));
    }

    private UUID request(Requester requester, LocalTime startTime, LocalTime endTime) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(requester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(requester, startTime, endTime)))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText());
    }

    private UUID request(
            Requester requester, LocalTime startTime, LocalTime endTime, String attendedPerson) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reservations/request")
                        .header("Authorization", requesterAuthorization(requester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(requester, startTime, endTime, attendedPerson)))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText());
    }

    private org.springframework.test.web.servlet.ResultActions approve(UUID reservationId) throws Exception {
        return mockMvc.perform(post("/api/reservations/{id}/approve", reservationId)
                .header("Authorization", receptionistAuthorization()));
    }

    private org.springframework.test.web.servlet.ResultActions cancel(UUID reservationId) throws Exception {
        return mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId)
                .header("Authorization", requesterAuthorization(regularRequester)));
    }

    private org.springframework.test.web.servlet.ResultActions cancelAsReceptionist(UUID reservationId)
            throws Exception {
        return mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId)
                .header("Authorization", receptionistAuthorization()));
    }

    private org.springframework.test.web.servlet.ResultActions createRoom(String name, String category)
            throws Exception {
        String categoryJson = category == null ? "null" : "\"" + category + "\"";
        String body = "{\"name\":\"" + name + "\",\"category\":" + categoryJson + "}";
        return mockMvc.perform(post("/api/rooms")
                .header("Authorization", receptionistAuthorization())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private org.springframework.test.web.servlet.ResultActions createRoomAs(
            String authorization, String name, String category) throws Exception {
        String body = "{\"name\":\"" + name + "\",\"category\":\"" + category + "\"}";
        return mockMvc.perform(post("/api/rooms")
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String requesterAuthorization(Requester requester) {
        return "Bearer " + jwtTokenProvider.issueToken(requester.getAccount(), requester.getId());
    }

    private String receptionistAuthorization() {
        return accountAuthorization(receptionistAccount);
    }

    private String accountAuthorization(Account account) {
        return "Bearer " + jwtTokenProvider.issueToken(account, null);
    }

    private Reservation findReservation(UUID reservationId) {
        return reservationRepository.findById(reservationId).orElseThrow();
    }
}
