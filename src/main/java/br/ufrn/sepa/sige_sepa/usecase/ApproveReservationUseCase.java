package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.ReservationConflictException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class ApproveReservationUseCase {

    private final ReservationRepository reservationRepository;

    public ApproveReservationUseCase(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Reservation execute(UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitação de reserva não encontrada."));

        Requester requester = reservation.getRequester();
        if (!requester.isEligibleForReservationApproval()) {
            throw new DomainValidationException(
                    "A solicitação não pode ser aprovada: o solicitante está pendente de regularidade sem exceção válida.");
        }

        reservation.approve();

        boolean hasApprovedConflict =
                reservationRepository
                        .existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                                reservation.getRoom().getId(),
                                reservation.getDate(),
                                ReservationStatus.APPROVED,
                                reservation.getEndTime(),
                                reservation.getStartTime(),
                                reservation.getId());
        if (hasApprovedConflict) {
            throw new ReservationConflictException(
                    "Já existe uma reserva aprovada nesse horário para a sala.");
        }

        return reservationRepository.save(reservation);
    }
}
