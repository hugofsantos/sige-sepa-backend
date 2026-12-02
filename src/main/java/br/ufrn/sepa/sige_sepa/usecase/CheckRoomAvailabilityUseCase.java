package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Component
public class CheckRoomAvailabilityUseCase {

    private static final long DEFAULT_DURATION_MINUTES = 50;

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;

    public CheckRoomAvailabilityUseCase(RoomRepository roomRepository,
                                        ReservationRepository reservationRepository) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public RoomAvailability execute(UUID roomId, LocalDate date,
                                    LocalTime startTime, LocalTime requestedEndTime) {
        if (roomId == null) {
            throw new DomainValidationException("A sala é obrigatória.");
        }
        roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Sala não encontrada."));
        if (date == null) {
            throw new DomainValidationException("A data é obrigatória.");
        }
        if (startTime == null) {
            throw new DomainValidationException("O horário de início é obrigatório.");
        }

        LocalTime endTime = requestedEndTime != null
                ? requestedEndTime
                : startTime.plusMinutes(DEFAULT_DURATION_MINUTES);
        if (!startTime.isBefore(endTime)) {
            throw new DomainValidationException("O horário de início deve ser anterior ao horário de término.");
        }

        List<Reservation> conflicts = reservationRepository
                .findAllByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                        roomId, date, ReservationStatus.APPROVED, endTime, startTime);
        return new RoomAvailability(startTime, endTime, conflicts);
    }

    public record RoomAvailability(
            LocalTime startTime,
            LocalTime endTime,
            List<Reservation> conflicts
    ) {
        public RoomAvailability {
            conflicts = List.copyOf(conflicts);
        }

        public boolean isAvailable() {
            return conflicts.isEmpty();
        }
    }
}
