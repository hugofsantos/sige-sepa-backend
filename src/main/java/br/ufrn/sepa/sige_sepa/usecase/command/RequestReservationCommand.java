package br.ufrn.sepa.sige_sepa.usecase.command;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record RequestReservationCommand(
        UUID requesterId,
        String attendedPerson,
        UUID roomId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime
) {
}
