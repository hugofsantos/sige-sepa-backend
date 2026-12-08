package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;

import java.util.UUID;

public record AccountResponse(UUID id, String email, Role role, boolean active) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getEmail(),
                account.getRole(),
                account.isActive());
    }
}
