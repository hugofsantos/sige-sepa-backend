package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.RegularityStatus;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;

import java.util.UUID;

public record RequesterResponse(
        UUID id,
        String fullName,
        String email,
        RequesterAffiliation affiliation,
        RegularityStatus regularityStatus,
        boolean regularityException,
        String exceptionObservation) {

    public static RequesterResponse fromForPrivilegedStaff(Requester requester) {
        return from(requester, requester.getExceptionObservation());
    }

    private static RequesterResponse from(Requester requester, String exceptionObservation) {
        return new RequesterResponse(
                requester.getId(),
                requester.getFullName(),
                requester.getAccount().getEmail(),
                requester.getAffiliation(),
                requester.getRegularityStatus(),
                requester.isRegularityException(),
                exceptionObservation);
    }
}
