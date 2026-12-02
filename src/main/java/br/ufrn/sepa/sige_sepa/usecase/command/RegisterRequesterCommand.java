package br.ufrn.sepa.sige_sepa.usecase.command;

import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;

public record RegisterRequesterCommand(
        String fullName,
        String email,
        String password,
        RequesterAffiliation affiliation) {
}
