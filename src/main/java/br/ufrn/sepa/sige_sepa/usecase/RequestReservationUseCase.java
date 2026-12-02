package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.ReservationConflictException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.RequestReservationCommand;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

@Component
public class RequestReservationUseCase {

    private static final long DEFAULT_DURATION_MINUTES = 50;

    private final RequesterRepository requesterRepository;
    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;

    public RequestReservationUseCase(RequesterRepository requesterRepository,
                                     RoomRepository roomRepository,
                                     ReservationRepository reservationRepository) {
        this.requesterRepository = requesterRepository;
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Reservation execute(RequestReservationCommand command) {
        Requester requester = requesterRepository.findById(command.requesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));
        Room room = roomRepository.findById(command.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Sala não encontrada."));

        if (command.startTime() == null) {
            throw new DomainValidationException("O horário de início é obrigatório.");
        }
        LocalTime endTime = command.endTime() != null
                ? command.endTime()
                : command.startTime().plusMinutes(DEFAULT_DURATION_MINUTES);

        Reservation reservation = Reservation.request(
                requester,
                requester.getAffiliation(),
                command.attendedPerson(),
                room,
                command.date(),
                command.startTime(),
                endTime);

        boolean hasApprovedConflict =
                reservationRepository.existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        command.roomId(),
                        command.date(),
                        ReservationStatus.APPROVED,
                        endTime,
                        command.startTime());
        if (hasApprovedConflict) {
            throw new ReservationConflictException("Já existe uma reserva aprovada nesse horário para a sala.");
        }

        return reservationRepository.save(reservation);
    }
}
