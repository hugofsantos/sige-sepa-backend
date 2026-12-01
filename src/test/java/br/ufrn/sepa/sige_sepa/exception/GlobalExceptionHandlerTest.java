package br.ufrn.sepa.sige_sepa.exception;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    @Test
    void mapsOptimisticLockingFailureToConflictWithRetryGuidance() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/reservations/1");

        var response = handler.handleOptimisticLockingFailure(
                new ObjectOptimisticLockingFailureException(Reservation.class, UUID.randomUUID()),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(
                "A reserva foi atualizada por outra operação. Recarregue os dados e tente novamente.",
                response.getBody().message());
    }
}
