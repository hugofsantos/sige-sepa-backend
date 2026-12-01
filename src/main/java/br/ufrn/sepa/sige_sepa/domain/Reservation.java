package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.InvalidStateTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private Requester requester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequesterAffiliation affiliation;

    @Column(name = "attended_person_name", nullable = false, length = 150)
    private String attendedPerson;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "reservation_date", nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status = ReservationStatus.PENDING;

    @Column(name = "status_reason", length = 500)
    private String statusReason;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Reservation() {
    }

    private Reservation(Requester requester, RequesterAffiliation affiliation, String attendedPerson,
                        Room room, LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.requester = requester;
        this.affiliation = affiliation;
        this.attendedPerson = attendedPerson;
        this.room = room;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public static Reservation request(Requester requester, RequesterAffiliation affiliation,
                                      String attendedPerson, Room room, LocalDate date,
                                      LocalTime startTime, LocalTime endTime) {
        if (requester == null) {
            throw new DomainValidationException("O solicitante é obrigatório.");
        }
        if (affiliation == null) {
            throw new DomainValidationException("O vínculo do solicitante é obrigatório.");
        }
        if (affiliation != requester.getAffiliation()) {
            throw new DomainValidationException("O vínculo informado deve corresponder ao vínculo do solicitante.");
        }
        if (attendedPerson == null || attendedPerson.isBlank()) {
            throw new DomainValidationException("O nome da pessoa atendida é obrigatório.");
        }
        String normalizedAttendedPerson = attendedPerson.strip();
        if (normalizedAttendedPerson.length() > 150) {
            throw new DomainValidationException("O nome da pessoa atendida deve ter no máximo 150 caracteres.");
        }
        if (room == null) {
            throw new DomainValidationException("A sala é obrigatória.");
        }
        if (date == null) {
            throw new DomainValidationException("A data da reserva é obrigatória.");
        }
        if (startTime == null) {
            throw new DomainValidationException("O horário de início é obrigatório.");
        }
        if (endTime == null) {
            throw new DomainValidationException("O horário de término é obrigatório.");
        }
        if (!startTime.isBefore(endTime)) {
            throw new DomainValidationException("O horário de início deve ser anterior ao horário de término.");
        }
        return new Reservation(requester, affiliation, normalizedAttendedPerson,
                room, date, startTime, endTime);
    }

    public void approve() {
        requireStatus(ReservationStatus.PENDING, "aprovada");
        this.status = ReservationStatus.APPROVED;
        this.statusReason = null;
    }

    public void reject(String reason) {
        requireStatus(ReservationStatus.PENDING, "recusada");
        this.statusReason = normalizeOptionalReason(reason);
        this.status = ReservationStatus.REJECTED;
    }

    public void cancel(String reason) {
        if (status != ReservationStatus.PENDING && status != ReservationStatus.APPROVED) {
            throw new InvalidStateTransitionException(
                    "Uma reserva no estado " + status + " não pode ser cancelada.");
        }
        this.statusReason = normalizeOptionalReason(reason);
        this.status = ReservationStatus.CANCELED;
    }

    public UUID getId() {
        return id;
    }

    public Requester getRequester() {
        return requester;
    }

    public RequesterAffiliation getAffiliation() {
        return affiliation;
    }

    public String getAttendedPerson() {
        return attendedPerson;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public Long getVersion() {
        return version;
    }

    private void requireStatus(ReservationStatus expectedStatus, String action) {
        if (status != expectedStatus) {
            throw new InvalidStateTransitionException(
                    "Uma reserva no estado " + status + " não pode ser " + action + ".");
        }
    }

    private static String normalizeOptionalReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String normalizedReason = reason.strip();
        if (normalizedReason.length() > 500) {
            throw new DomainValidationException("O motivo deve ter no máximo 500 caracteres.");
        }
        return normalizedReason;
    }
}
