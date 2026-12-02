package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountTest {

    @Test
    void createNormalizesEmailAndStartsActive() {
        Account account = Account.create("  USER@Example.COM ", "password-hash", Role.REQUESTER);

        assertEquals("user@example.com", account.getEmail());
        assertEquals(Role.REQUESTER, account.getRole());
        assertTrue(account.isActive());

        account.deactivate();
        assertFalse(account.isActive());
        account.activate();
        assertTrue(account.isActive());
    }

    @Test
    void createRejectsInvalidRequiredFields() {
        assertThrows(DomainValidationException.class,
                () -> Account.create(null, "password-hash", Role.REQUESTER));
        assertThrows(DomainValidationException.class,
                () -> Account.create("not-an-email", "password-hash", Role.REQUESTER));
        assertThrows(DomainValidationException.class,
                () -> Account.create("user@example.com", null, Role.REQUESTER));
        assertThrows(DomainValidationException.class,
                () -> Account.create("user@example.com", "password-hash", null));
    }
}
