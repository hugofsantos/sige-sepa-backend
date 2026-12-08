package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoomTest {

    @Test
    void createTrimsNameAndPreservesCategory() {
        Room room = Room.create("  Sala 1  ", RoomCategory.ADULTA);

        assertEquals("Sala 1", room.getName());
        assertEquals(RoomCategory.ADULTA, room.getCategory());
    }

    @Test
    void createRejectsMissingOrInvalidRequiredFields() {
        assertThrows(DomainValidationException.class,
                () -> Room.create(null, RoomCategory.ADULTA));
        assertThrows(DomainValidationException.class,
                () -> Room.create(" ", RoomCategory.ADULTA));
        assertThrows(DomainValidationException.class,
                () -> Room.create("a".repeat(101), RoomCategory.ADULTA));
        assertThrows(DomainValidationException.class,
                () -> Room.create("Sala 1", null));
    }
}
