package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReservationTest {

    @Test
    void requestCreatesPendingReservation() {
        Reservation reservation = Reservation.request(
                Requester.create(" Ana Silva ", RequesterAffiliation.ESTAGIARIO_4_ANO, requesterAccount()),
                RequesterAffiliation.ESTAGIARIO_4_ANO,
                " Cliente ",
                Room.create("Sala 1", RoomCategory.ATENDIMENTO),
                LocalDate.of(2026, 12, 1),
                LocalTime.of(9, 0),
                LocalTime.of(10, 0));

        assertEquals(ReservationStatus.PENDING, reservation.getStatus());
        assertEquals("Cliente", reservation.getAttendedPerson());
    }

    @Test
    void requestRejectsInvalidTimeRange() {
        assertThrows(DomainValidationException.class, () -> Reservation.request(
                Requester.create("Ana Silva", RequesterAffiliation.ESTAGIARIO_4_ANO, requesterAccount()),
                RequesterAffiliation.ESTAGIARIO_4_ANO,
                "Cliente",
                Room.create("Sala 1", RoomCategory.ATENDIMENTO),
                LocalDate.of(2026, 12, 1),
                LocalTime.of(10, 0),
                LocalTime.of(10, 0)));
    }

    @Test
    void rejectedReservationStoresReasonAndCannotBeCanceled() {
        Reservation reservation = newPendingReservation();

        reservation.reject("  Sala indisponível  ");

        assertEquals(ReservationStatus.REJECTED, reservation.getStatus());
        assertEquals("Sala indisponível", reservation.getStatusReason());
        assertThrows(InvalidStateTransitionException.class, () -> reservation.cancel(null));
    }

    @Test
    void approvedReservationCanBeCanceledAndReasonIsOptional() {
        Reservation reservation = newPendingReservation();
        reservation.approve();
        reservation.cancel(null);

        assertEquals(ReservationStatus.CANCELED, reservation.getStatus());
        assertNull(reservation.getStatusReason());
        assertThrows(InvalidStateTransitionException.class, reservation::approve);
    }

    @Test
    void requesterExceptionRequiresPendingStatusAndObservation() {
        Requester requester = Requester.create("Ana Silva", RequesterAffiliation.DOCENTE, requesterAccount());

        assertThrows(InvalidStateTransitionException.class, () -> requester.grantException("Liberado"));
        requester.markAsPending();
        assertThrows(DomainValidationException.class, () -> requester.grantException(" "));

        requester.grantException("Liberado pela coordenação");

        assertEquals(RegularityStatus.PENDENTE, requester.getRegularityStatus());
        assertEquals("Liberado pela coordenação", requester.getExceptionObservation());
    }

    private Reservation newPendingReservation() {
        return Reservation.request(
                Requester.create("Ana Silva", RequesterAffiliation.ESTAGIARIO_4_ANO, requesterAccount()),
                RequesterAffiliation.ESTAGIARIO_4_ANO,
                "Cliente",
                Room.create("Sala 1", RoomCategory.ATENDIMENTO),
                LocalDate.of(2026, 12, 1),
                LocalTime.of(9, 0),
                LocalTime.of(10, 0));
    }

    private Account requesterAccount() {
        return Account.create("requester@example.com", "password-hash", Role.REQUESTER);
    }
}
