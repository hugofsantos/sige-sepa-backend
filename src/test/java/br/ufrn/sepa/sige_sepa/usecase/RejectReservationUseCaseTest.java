package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RejectReservationUseCaseTest {

    private static final UUID RESERVATION_ID = UUID.randomUUID();

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private Reservation reservation;

    private RejectReservationUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RejectReservationUseCase(reservationRepository);
    }

    @Test
    void rejectsReservationWithOptionalReasonAndPersists() {
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        assertEquals(reservation, useCase.execute(RESERVATION_ID, "Sala indisponível"));

        verify(reservation).reject("Sala indisponível");
        verify(reservationRepository).save(reservation);
    }

    @Test
    void rejectsMissingReservation() {
        when(reservationRepository.findById(RESERVATION_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> useCase.execute(RESERVATION_ID, null));
    }
}
