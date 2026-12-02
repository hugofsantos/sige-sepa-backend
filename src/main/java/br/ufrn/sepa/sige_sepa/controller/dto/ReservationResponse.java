package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID requesterId,
        RequesterAffiliation affiliation,
        String attendedPerson,
        UUID roomId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        ReservationStatus status,
        String statusReason,
        String exceptionObservation,
        Long version
) {

    public static ReservationResponse fromForRequester(Reservation reservation) {
        return from(reservation, false);
    }

    public static ReservationResponse fromForReceptionist(Reservation reservation) {
        return from(reservation, true);
    }

    private static ReservationResponse from(Reservation reservation, boolean includeExceptionObservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getRequester().getId(),
                reservation.getAffiliation(),
                reservation.getAttendedPerson(),
                reservation.getRoom().getId(),
                reservation.getDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus(),
                reservation.getStatusReason(),
                includeExceptionObservation
                        ? reservation.getRequester().getExceptionObservation()
                        : null,
                reservation.getVersion());
    }
}
