package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    @EntityGraph(attributePaths = {"requester", "room"})
    @Query("""
            select reservation
            from Reservation reservation
            where coalesce(:date, reservation.date) = reservation.date
              and coalesce(:roomId, reservation.room.id) = reservation.room.id
              and coalesce(:status, reservation.status) = reservation.status
              and (:requesterName = ''
                   or lower(reservation.requester.fullName) like lower(concat('%', :requesterName, '%')))
              and (:attendedPerson = ''
                   or lower(reservation.attendedPerson) like lower(concat('%', :attendedPerson, '%')))
            order by reservation.date, reservation.startTime
            """)
    List<Reservation> findAllFiltered(
            @Param("date") LocalDate date,
            @Param("roomId") UUID roomId,
            @Param("status") ReservationStatus status,
            @Param("requesterName") String requesterName,
            @Param("attendedPerson") String attendedPerson);

    @EntityGraph(attributePaths = {"requester", "room"})
    @Query("""
            select reservation
            from Reservation reservation
            where reservation.requester.id = :requesterId
              and (:date is null or reservation.date = :date)
              and (:roomId is null or reservation.room.id = :roomId)
              and (:status is null or reservation.status = :status)
            order by reservation.date, reservation.startTime
            """)
    List<Reservation> findAllFilteredForRequester(
            @Param("requesterId") UUID requesterId,
            @Param("date") LocalDate date,
            @Param("roomId") UUID roomId,
            @Param("status") ReservationStatus status);

    @EntityGraph(attributePaths = {"requester", "room"})
    List<Reservation> findAllByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
            UUID roomId, LocalDate date, ReservationStatus status,
            LocalTime requestedEndTime, LocalTime requestedStartTime);

    boolean existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID roomId, LocalDate date, ReservationStatus status,
            LocalTime requestedEndTime, LocalTime requestedStartTime);

    boolean existsByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            UUID roomId, LocalDate date, ReservationStatus status,
            LocalTime requestedEndTime, LocalTime requestedStartTime, UUID excludedReservationId);
}
