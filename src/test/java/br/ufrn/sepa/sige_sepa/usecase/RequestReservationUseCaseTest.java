package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.domain.RoomCategory;
import br.ufrn.sepa.sige_sepa.exception.ReservationConflictException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.RequestReservationCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequestReservationUseCaseTest {

    private static final UUID REQUESTER_ID = UUID.randomUUID();
    private static final UUID ROOM_ID = UUID.randomUUID();
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    private static final LocalTime START_TIME = LocalTime.of(9, 0);

    @Mock
    private RequesterRepository requesterRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private RequestReservationUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RequestReservationUseCase(
                requesterRepository, roomRepository, reservationRepository);
    }

    @Test
    void defaultsToFiftyMinutesAndAllowsPendingRequester() {
        stubExistingRequesterAndRoom();
        stubSave();
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ROOM_ID, DATE, ReservationStatus.APPROVED,
                LocalTime.of(9, 50), START_TIME)).thenReturn(false);

        Reservation reservation = useCase.execute(command(null));

        assertEquals(START_TIME.plusMinutes(50), reservation.getEndTime());
        assertEquals(ReservationStatus.PENDING, reservation.getStatus());
        verify(reservationRepository).existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ROOM_ID, DATE, ReservationStatus.APPROVED,
                LocalTime.of(9, 50), START_TIME);
    }

    @Test
    void usesProvidedEndTime() {
        stubExistingRequesterAndRoom();
        stubSave();
        LocalTime endTime = LocalTime.of(10, 15);
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ROOM_ID, DATE, ReservationStatus.APPROVED, endTime, START_TIME)).thenReturn(false);

        Reservation reservation = useCase.execute(command(endTime));

        assertEquals(endTime, reservation.getEndTime());
    }

    @Test
    void rejectsConflictWithApprovedReservation() {
        stubExistingRequesterAndRoom();
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ROOM_ID, DATE, ReservationStatus.APPROVED,
                LocalTime.of(9, 50), START_TIME)).thenReturn(true);

        assertThrows(ReservationConflictException.class, () -> useCase.execute(command(null)));
    }

    @Test
    void rejectsMissingRequester() {
        when(requesterRepository.findById(REQUESTER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> useCase.execute(command(null)));
    }

    private void stubExistingRequesterAndRoom() {
        Requester requester = Requester.create(
                "Solicitante",
                RequesterAffiliation.ESTAGIARIO_4_ANO,
                Account.create("requester@example.com", "password-hash", Role.REQUESTER));
        requester.markAsPending();
        Room room = Room.create("Sala 1", RoomCategory.ATENDIMENTO);
        when(requesterRepository.findById(REQUESTER_ID)).thenReturn(Optional.of(requester));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
    }

    private void stubSave() {
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private RequestReservationCommand command(LocalTime endTime) {
        return new RequestReservationCommand(
                REQUESTER_ID,
                RequesterAffiliation.ESTAGIARIO_4_ANO,
                "Pessoa atendida",
                ROOM_ID,
                DATE,
                START_TIME,
                endTime);
    }
}
