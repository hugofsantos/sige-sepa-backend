package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequesterRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull RequesterAffiliation affiliation) {
}
