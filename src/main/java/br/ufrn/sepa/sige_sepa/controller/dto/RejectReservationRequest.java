package br.ufrn.sepa.sige_sepa.controller.dto;

import jakarta.validation.constraints.Size;

public record RejectReservationRequest(
        @Size(max = 500) String reason
) {
}
