package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListReservationsUseCaseTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private Reservation reservation;

    private ListReservationsUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ListReservationsUseCase(reservationRepository);
    }

    @Test
    void returnsReservationsUsingOptionalFilters() {
        LocalDate date = LocalDate.of(2026, 12, 2);
        UUID roomId = UUID.randomUUID();
        when(reservationRepository.findAllFiltered(
                date, roomId, ReservationStatus.PENDING, "Solicitante", "atendida"))
                .thenReturn(List.of(reservation));

        List<Reservation> result = useCase.execute(
                date, roomId, ReservationStatus.PENDING, "  Solicitante  ", " atendida ");

        assertEquals(List.of(reservation), result);
        verify(reservationRepository).findAllFiltered(
                date, roomId, ReservationStatus.PENDING, "Solicitante", "atendida");
    }

    @Test
    void allowsListingWithoutFiltersAndIgnoresBlankTextFilters() {
        when(reservationRepository.findAllFiltered(null, null, null, "", "")).thenReturn(List.of());

        assertEquals(List.of(), useCase.execute(null, null, null, " ", "\t "));
        verify(reservationRepository).findAllFiltered(null, null, null, "", "");
    }
}
