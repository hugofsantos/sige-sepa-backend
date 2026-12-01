package br.ufrn.sepa.sige_sepa.usecase.command;

import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record RequestReservationCommand(
        UUID requesterId,
        RequesterAffiliation affiliation,
        String attendedPerson,
        UUID roomId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime
) {
}
