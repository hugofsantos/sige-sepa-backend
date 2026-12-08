package br.ufrn.sepa.sige_sepa.controller.dto;

import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.domain.RoomCategory;

import java.util.UUID;

public record RoomResponse(UUID id, String name, RoomCategory category) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getCategory());
    }
}
