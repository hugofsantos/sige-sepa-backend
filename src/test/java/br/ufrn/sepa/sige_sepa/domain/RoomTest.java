package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoomTest {

    @Test
    void createTrimsNameAndPreservesCategory() {
        Room room = Room.create("  Sala 1  ", RoomCategory.ATENDIMENTO);

        assertEquals("Sala 1", room.getName());
        assertEquals(RoomCategory.ATENDIMENTO, room.getCategory());
    }

    @Test
    void createRejectsMissingOrInvalidRequiredFields() {
        assertThrows(DomainValidationException.class,
                () -> Room.create(null, RoomCategory.ATENDIMENTO));
        assertThrows(DomainValidationException.class,
                () -> Room.create(" ", RoomCategory.ATENDIMENTO));
        assertThrows(DomainValidationException.class,
                () -> Room.create("a".repeat(101), RoomCategory.ATENDIMENTO));
        assertThrows(DomainValidationException.class,
                () -> Room.create("Sala 1", null));
    }
}
