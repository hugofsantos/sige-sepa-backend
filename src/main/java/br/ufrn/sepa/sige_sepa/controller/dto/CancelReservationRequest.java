package br.ufrn.sepa.sige_sepa.controller.dto;

import jakarta.validation.constraints.Size;

public record CancelReservationRequest(
        @Size(max = 500) String reason
) {
}
