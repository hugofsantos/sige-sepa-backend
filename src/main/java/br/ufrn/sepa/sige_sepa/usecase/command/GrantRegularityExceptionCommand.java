package br.ufrn.sepa.sige_sepa.usecase.command;

import java.util.UUID;

public record GrantRegularityExceptionCommand(UUID requesterId, String observation) {
}
