package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.Reservation;

import java.time.LocalTime;

public record AvailabilityConflictResponse(LocalTime startTime, LocalTime endTime) {

    public static AvailabilityConflictResponse from(Reservation reservation) {
        return new AvailabilityConflictResponse(reservation.getStartTime(), reservation.getEndTime());
    }
}
