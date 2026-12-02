package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.usecase.LoginResult;

import java.util.UUID;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UUID accountId,
        String role,
        UUID requesterId) {

    public static LoginResponse from(LoginResult result) {
        return new LoginResponse(
                result.token(),
                "Bearer",
                result.expiresInSeconds(),
                result.accountId(),
                result.role().name(),
                result.requesterId());
    }
}
