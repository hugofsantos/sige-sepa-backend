package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.domain.RoomCategory;
import br.ufrn.sepa.sige_sepa.exception.InvalidStateTransitionException;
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
class CancelReservationUseCaseTest {

    private static final UUID RESERVATION_ID = UUID.randomUUID();

    @Mock
    private ReservationRepository reservationRepository;

    private CancelReservationUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CancelReservationUseCase(reservationRepository);
    }

    @Test
    void cancelsPendingReservationAndPersists() {
        Reservation reservation = newPendingReservation();
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation canceled = useCase.execute(RESERVATION_ID, "Solicitação retirada");

        assertEquals(ReservationStatus.CANCELED, canceled.getStatus());
        assertEquals("Solicitação retirada", canceled.getStatusReason());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void cancelsApprovedReservationAndReleasesItsStatus() {
        Reservation reservation = newPendingReservation();
        reservation.approve();
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        Reservation canceled = useCase.execute(RESERVATION_ID, null);

        assertEquals(ReservationStatus.CANCELED, canceled.getStatus());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void doesNotPersistAlreadyCanceledReservation() {
        Reservation reservation = newPendingReservation();
        reservation.cancel(null);
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));

        assertThrows(InvalidStateTransitionException.class,
                () -> useCase.execute(RESERVATION_ID, null));

        verify(reservationRepository, never()).save(reservation);
    }

    @Test
    void doesNotPersistRejectedReservation() {
        Reservation reservation = newPendingReservation();
        reservation.reject("Indisponível");
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));

        assertThrows(InvalidStateTransitionException.class,
                () -> useCase.execute(RESERVATION_ID, null));

        verify(reservationRepository, never()).save(reservation);
    }

    @Test
    void rejectsMissingReservation() {
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> useCase.execute(RESERVATION_ID, null));
    }

    private Reservation newPendingReservation() {
        Requester requester = Requester.create(
                "Solicitante",
                RequesterAffiliation.DOCENTE,
                Account.create("requester@example.com", "password-hash", Role.REQUESTER));
        Room room = Room.create("Sala 1", RoomCategory.ATENDIMENTO);
        return Reservation.request(
                requester,
                RequesterAffiliation.DOCENTE,
                "Pessoa atendida",
                room,
                LocalDate.of(2026, 12, 1),
                LocalTime.of(9, 0),
                LocalTime.of(9, 50));
    }
}
