package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
public class ListReservationsUseCase {

    private final ReservationRepository reservationRepository;

    public ListReservationsUseCase(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public List<Reservation> execute(LocalDate date, UUID roomId, ReservationStatus status) {
        return reservationRepository.findAllFiltered(date, roomId, status);
    }

    @Transactional(readOnly = true)
    public List<Reservation> executeForRequester(
            UUID requesterId, LocalDate date, UUID roomId, ReservationStatus status) {
        return reservationRepository.findAllFilteredForRequester(requesterId, date, roomId, status);
    }
}
