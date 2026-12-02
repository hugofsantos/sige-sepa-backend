package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequesterTest {

    @Test
    void createTrimsNameAndStartsRegularWithoutException() {
        Requester requester = Requester.create("  Ana Silva  ", RequesterAffiliation.DOCENTE, requesterAccount());

        assertEquals("Ana Silva", requester.getFullName());
        assertEquals(RequesterAffiliation.DOCENTE, requester.getAffiliation());
        assertEquals(RegularityStatus.REGULAR, requester.getRegularityStatus());
        assertFalse(requester.isRegularityException());
        assertNull(requester.getExceptionObservation());
        assertTrue(requester.isEligibleForReservationApproval());
    }

    @Test
    void createRejectsMissingOrInvalidRequiredFields() {
        assertThrows(DomainValidationException.class,
                () -> Requester.create(null, RequesterAffiliation.DOCENTE, requesterAccount()));
        assertThrows(DomainValidationException.class,
                () -> Requester.create("  ", RequesterAffiliation.DOCENTE, requesterAccount()));
        assertThrows(DomainValidationException.class,
                () -> Requester.create("Ana", null, requesterAccount()));
        assertThrows(DomainValidationException.class,
                () -> Requester.create("a".repeat(151), RequesterAffiliation.DOCENTE, requesterAccount()));
        assertThrows(DomainValidationException.class,
                () -> Requester.create(
                        "Ana",
                        RequesterAffiliation.DOCENTE,
                        Account.create("registrar@example.com", "password-hash", Role.REGISTRAR)));
        assertThrows(DomainValidationException.class,
                () -> Requester.create("Ana", RequesterAffiliation.DOCENTE, null));
    }

    @Test
    void markAsPendingDisablesApprovalUntilValidExceptionIsGranted() {
        Requester requester = Requester.create("Ana", RequesterAffiliation.DOCENTE, requesterAccount());

        assertThrows(InvalidStateTransitionException.class,
                () -> requester.grantException("Liberado"));
        requester.markAsPending();

        assertEquals(RegularityStatus.PENDENTE, requester.getRegularityStatus());
        assertFalse(requester.isRegularityException());
        assertNull(requester.getExceptionObservation());
        assertFalse(requester.isEligibleForReservationApproval());

        assertThrows(DomainValidationException.class, () -> requester.grantException(null));
        assertThrows(DomainValidationException.class, () -> requester.grantException("  "));
        assertThrows(DomainValidationException.class,
                () -> requester.grantException("a".repeat(501)));

        requester.grantException(" Liberado pela coordenação ");

        assertTrue(requester.isRegularityException());
        assertEquals("Liberado pela coordenação", requester.getExceptionObservation());
        assertTrue(requester.isEligibleForReservationApproval());
    }

    @Test
    void markAsRegularClearsExceptionAndObservation() {
        Requester requester = Requester.create("Ana", RequesterAffiliation.DOCENTE, requesterAccount());
        requester.markAsPending();
        requester.grantException("Liberado pela coordenação");

        requester.markAsRegular();

        assertEquals(RegularityStatus.REGULAR, requester.getRegularityStatus());
        assertFalse(requester.isRegularityException());
        assertNull(requester.getExceptionObservation());
        assertTrue(requester.isEligibleForReservationApproval());
    }

    private Account requesterAccount() {
        return Account.create("requester@example.com", "password-hash", Role.REQUESTER);
    }
}
