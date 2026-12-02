package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.exception.ForbiddenOperationException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class CancelReservationUseCase {

    private final ReservationRepository reservationRepository;

    public CancelReservationUseCase(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Reservation execute(UUID reservationId, String reason) {
        return cancel(reservationId, reason, null);
    }

    @Transactional
    public Reservation executeForRequester(UUID reservationId, String reason, UUID requesterId) {
        if (requesterId == null) {
            throw new ForbiddenOperationException("O token não contém um solicitante válido.");
        }
        return cancel(reservationId, reason, requesterId);
    }

    private Reservation cancel(UUID reservationId, String reason, UUID requesterId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada."));
        if (requesterId != null && !requesterId.equals(reservation.getRequester().getId())) {
            throw new ForbiddenOperationException("Você não pode cancelar a reserva de outro solicitante.");
        }
        reservation.cancel(reason);
        return reservationRepository.save(reservation);
    }
}
