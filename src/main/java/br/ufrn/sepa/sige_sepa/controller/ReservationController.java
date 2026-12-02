package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.controller.dto.CancelReservationRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RejectReservationRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RequestReservationRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.ReservationResponse;
import br.ufrn.sepa.sige_sepa.controller.dto.ReservationStatusResponse;
import br.ufrn.sepa.sige_sepa.usecase.ApproveReservationUseCase;
import br.ufrn.sepa.sige_sepa.usecase.CancelReservationUseCase;
import br.ufrn.sepa.sige_sepa.usecase.RequestReservationUseCase;
import br.ufrn.sepa.sige_sepa.usecase.RejectReservationUseCase;
import br.ufrn.sepa.sige_sepa.usecase.ListReservationsUseCase;
import br.ufrn.sepa.sige_sepa.usecase.command.RequestReservationCommand;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final RequestReservationUseCase requestReservationUseCase;
    private final ApproveReservationUseCase approveReservationUseCase;
    private final RejectReservationUseCase rejectReservationUseCase;
    private final CancelReservationUseCase cancelReservationUseCase;
    private final ListReservationsUseCase listReservationsUseCase;

    public ReservationController(RequestReservationUseCase requestReservationUseCase,
                                 ApproveReservationUseCase approveReservationUseCase,
                                 RejectReservationUseCase rejectReservationUseCase,
                                 CancelReservationUseCase cancelReservationUseCase,
                                 ListReservationsUseCase listReservationsUseCase) {
        this.requestReservationUseCase = requestReservationUseCase;
        this.approveReservationUseCase = approveReservationUseCase;
        this.rejectReservationUseCase = rejectReservationUseCase;
        this.cancelReservationUseCase = cancelReservationUseCase;
        this.listReservationsUseCase = listReservationsUseCase;
    }

    @GetMapping
    public ResponseEntity<List<ReservationResponse>> listReservations(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) UUID roomId,
            @RequestParam(required = false) ReservationStatus status) {
        List<ReservationResponse> reservations = listReservationsUseCase.execute(date, roomId, status).stream()
                .map(ReservationResponse::from)
                .toList();
        return ResponseEntity.ok(reservations);
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> requestReservation(
            @Valid @RequestBody RequestReservationRequest request) {
        Reservation reservation = requestReservationUseCase.execute(new RequestReservationCommand(
                request.requesterId(),
                request.affiliation(),
                request.attendedPerson(),
                request.roomId(),
                request.date(),
                request.startTime(),
                request.endTime()));
        ReservationResponse response = ReservationResponse.from(
                reservation, request.requesterId(), request.roomId());
        return ResponseEntity.created(URI.create("/api/reservations/" + reservation.getId())).body(response);
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ReservationStatusResponse> approveReservation(@PathVariable UUID id) {
        Reservation reservation = approveReservationUseCase.execute(id);
        return ResponseEntity.ok(ReservationStatusResponse.from(reservation));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ReservationStatusResponse> rejectReservation(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) RejectReservationRequest request) {
        String reason = request == null ? null : request.reason();
        Reservation reservation = rejectReservationUseCase.execute(id, reason);
        return ResponseEntity.ok(ReservationStatusResponse.from(reservation));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ReservationStatusResponse> cancelReservation(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) CancelReservationRequest request) {
        String reason = request == null ? null : request.reason();
        Reservation reservation = cancelReservationUseCase.execute(id, reason);
        return ResponseEntity.ok(ReservationStatusResponse.from(reservation));
    }
}
