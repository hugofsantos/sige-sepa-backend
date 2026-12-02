package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.usecase.CheckRoomAvailabilityUseCase.RoomAvailability;

import java.time.LocalTime;
import java.util.List;

public record RoomAvailabilityResponse(
        boolean available,
        LocalTime startTime,
        LocalTime endTime,
        List<AvailabilityConflictResponse> conflicts
) {

    public static RoomAvailabilityResponse from(RoomAvailability availability) {
        List<AvailabilityConflictResponse> conflicts = availability.conflicts().stream()
                .map(AvailabilityConflictResponse::from)
                .toList();
        return new RoomAvailabilityResponse(
                availability.isAvailable(),
                availability.startTime(),
                availability.endTime(),
                conflicts);
    }
}
