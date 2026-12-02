package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Role;

import java.util.UUID;

public record LoginResult(
        String token,
        long expiresInSeconds,
        UUID accountId,
        Role role,
        UUID requesterId) {
}
