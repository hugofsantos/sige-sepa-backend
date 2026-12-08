package br.ufrn.sepa.sige_sepa.usecase.command;

import java.util.UUID;

public record MarkRequesterPendingCommand(UUID requesterId) {
}
