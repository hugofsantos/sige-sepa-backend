package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.RegularityStatus;
import br.ufrn.sepa.sige_sepa.domain.Requester;

import java.util.UUID;

public record RequesterRegularityResponse(
        UUID requesterId,
        RegularityStatus regularityStatus,
        boolean regularityException,
        String exceptionObservation) {

    public static RequesterRegularityResponse from(Requester requester) {
        return new RequesterRegularityResponse(
                requester.getId(),
                requester.getRegularityStatus(),
                requester.isRegularityException(),
                requester.getExceptionObservation());
    }
}
