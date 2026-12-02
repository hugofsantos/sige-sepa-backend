package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.controller.dto.RoomAvailabilityResponse;
import br.ufrn.sepa.sige_sepa.usecase.CheckRoomAvailabilityUseCase;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/rooms")
public class RoomAvailabilityController {

    private final CheckRoomAvailabilityUseCase checkRoomAvailabilityUseCase;

    public RoomAvailabilityController(CheckRoomAvailabilityUseCase checkRoomAvailabilityUseCase) {
        this.checkRoomAvailabilityUseCase = checkRoomAvailabilityUseCase;
    }

    @GetMapping("/{roomId}/availability")
    public ResponseEntity<RoomAvailabilityResponse> checkAvailability(
            @PathVariable UUID roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime endTime) {
        var availability = checkRoomAvailabilityUseCase.execute(roomId, date, startTime, endTime);
        return ResponseEntity.ok(RoomAvailabilityResponse.from(availability));
    }
}
