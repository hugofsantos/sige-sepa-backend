package br.ufrn.sepa.sige_sepa.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GrantExceptionRequest(
        @NotBlank @Size(max = 500) String observation) {
}
