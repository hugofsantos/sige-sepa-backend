package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.controller.dto.CreateRoomRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RoomResponse;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.usecase.CreateRoomUseCase;
import br.ufrn.sepa.sige_sepa.usecase.ListRoomsUseCase;
import br.ufrn.sepa.sige_sepa.usecase.command.CreateRoomCommand;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final CreateRoomUseCase createRoomUseCase;
    private final ListRoomsUseCase listRoomsUseCase;

    public RoomController(CreateRoomUseCase createRoomUseCase, ListRoomsUseCase listRoomsUseCase) {
        this.createRoomUseCase = createRoomUseCase;
        this.listRoomsUseCase = listRoomsUseCase;
    }

    @PostMapping
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody CreateRoomRequest request) {
        Room room = createRoomUseCase.execute(new CreateRoomCommand(request.name(), request.category()));
        return ResponseEntity.created(URI.create("/api/rooms/" + room.getId()))
                .body(RoomResponse.from(room));
    }

    @GetMapping
    public ResponseEntity<List<RoomResponse>> listRooms() {
        return ResponseEntity.ok(listRoomsUseCase.execute().stream()
                .map(RoomResponse::from)
                .toList());
    }
}
