package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.RegularityStatus;
import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.ReservationConflictException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApproveReservationUseCaseTest {

    private static final UUID RESERVATION_ID = UUID.randomUUID();
    private static final UUID ROOM_ID = UUID.randomUUID();
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    private static final LocalTime START = LocalTime.of(9, 0);
    private static final LocalTime END = LocalTime.of(9, 50);

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private Reservation reservation;

    @Mock
    private Room room;

    private ApproveReservationUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ApproveReservationUseCase(reservationRepository);
    }

    @Test
    void approvesRegularRequesterAndChecksOtherApprovedReservations() {
        Requester requester = Requester.create("Solicitante", RequesterAffiliation.DOCENTE, requesterAccount());
        stubReservation(requester);
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                ROOM_ID, DATE, ReservationStatus.APPROVED, END, START, RESERVATION_ID)).thenReturn(false);
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        assertEquals(reservation, useCase.execute(RESERVATION_ID));

        verify(reservation).approve();
        verify(reservationRepository).save(reservation);
    }

    @Test
    void permitsPendingRequesterWithValidExceptionObservation() {
        Requester requester = Requester.create("Solicitante", RequesterAffiliation.DOCENTE, requesterAccount());
        requester.markAsPending();
        requester.grantException("Liberado pela coordenação");
        stubReservation(requester);
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                ROOM_ID, DATE, ReservationStatus.APPROVED, END, START, RESERVATION_ID)).thenReturn(false);
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        useCase.execute(RESERVATION_ID);

        assertEquals(RegularityStatus.PENDENTE, requester.getRegularityStatus());
        verify(reservation).approve();
    }

    @Test
    void blocksPendingRequesterWithoutException() {
        Requester requester = Requester.create("Solicitante", RequesterAffiliation.DOCENTE, requesterAccount());
        requester.markAsPending();
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));
        when(reservation.getRequester()).thenReturn(requester);

        assertThrows(DomainValidationException.class, () -> useCase.execute(RESERVATION_ID));

        verify(reservation, never()).approve();
        verify(reservationRepository, never())
                .existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                        ROOM_ID, DATE, ReservationStatus.APPROVED, END, START, RESERVATION_ID);
        verify(reservationRepository, never()).save(reservation);
    }

    @Test
    void rejectsConflictAgainstAnotherApprovedReservation() {
        Requester requester = Requester.create("Solicitante", RequesterAffiliation.DOCENTE, requesterAccount());
        stubReservation(requester);
        when(reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                ROOM_ID, DATE, ReservationStatus.APPROVED, END, START, RESERVATION_ID)).thenReturn(true);

        assertThrows(ReservationConflictException.class, () -> useCase.execute(RESERVATION_ID));

        verify(reservation).approve();
        verify(reservationRepository, never()).save(reservation);
    }

    @Test
    void rejectsMissingReservation() {
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> useCase.execute(RESERVATION_ID));
    }

    private void stubReservation(Requester requester) {
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));
        when(reservation.getRequester()).thenReturn(requester);
        when(reservation.getRoom()).thenReturn(room);
        when(room.getId()).thenReturn(ROOM_ID);
        when(reservation.getDate()).thenReturn(DATE);
        when(reservation.getStartTime()).thenReturn(START);
        when(reservation.getEndTime()).thenReturn(END);
        when(reservation.getId()).thenReturn(RESERVATION_ID);
    }

    private Account requesterAccount() {
        return Account.create("requester@example.com", "password-hash", Role.REQUESTER);
    }
}
