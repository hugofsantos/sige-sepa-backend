package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.Role;

import java.util.UUID;

public record RegisterRequesterResponse(
        UUID accountId,
        UUID requesterId,
        String email,
        Role role) {

    public static RegisterRequesterResponse from(Requester requester) {
        return new RegisterRequesterResponse(
                requester.getAccount().getId(),
                requester.getId(),
                requester.getAccount().getEmail(),
                requester.getAccount().getRole());
    }
}
