package br.ufrn.sepa.sige_sepa.usecase.command;

import br.ufrn.sepa.sige_sepa.domain.Role;

public record CreateStaffAccountCommand(String email, String password, Role role) {
}
