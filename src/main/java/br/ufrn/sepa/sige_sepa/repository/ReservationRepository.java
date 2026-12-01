package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    boolean existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID roomId, LocalDate date, ReservationStatus status,
            LocalTime requestedEndTime, LocalTime requestedStartTime);

    boolean existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            UUID roomId, LocalDate date, ReservationStatus status,
            LocalTime requestedEndTime, LocalTime requestedStartTime, UUID excludedReservationId);
}
