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
        Long version
) {

    public static ReservationResponse from(Reservation reservation, UUID requesterId, UUID roomId) {
        return new ReservationResponse(
                reservation.getId(),
                requesterId,
                reservation.getAffiliation(),
                reservation.getAttendedPerson(),
                roomId,
                reservation.getDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus(),
                reservation.getStatusReason(),
                reservation.getVersion());
    }

    public static ReservationResponse from(Reservation reservation) {
        return from(
                reservation,
                reservation.getRequester().getId(),
                reservation.getRoom().getId());
    }
}
