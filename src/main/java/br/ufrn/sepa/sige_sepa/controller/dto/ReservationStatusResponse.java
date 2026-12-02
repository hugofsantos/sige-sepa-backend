package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;

import java.util.UUID;

public record ReservationStatusResponse(
        UUID id,
        ReservationStatus status,
        String statusReason,
        String exceptionObservation
) {

    public static ReservationStatusResponse fromForRequester(Reservation reservation) {
        return new ReservationStatusResponse(
                reservation.getId(),
                reservation.getStatus(),
                reservation.getStatusReason(),
                null);
    }

    public static ReservationStatusResponse fromForReceptionist(Reservation reservation) {
        return new ReservationStatusResponse(
                reservation.getId(),
                reservation.getStatus(),
                reservation.getStatusReason(),
                reservation.getRequester().getExceptionObservation());
    }
}
