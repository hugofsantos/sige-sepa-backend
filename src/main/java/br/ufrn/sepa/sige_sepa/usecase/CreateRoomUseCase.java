package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.exception.RoomNameAlreadyExistsException;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.CreateRoomCommand;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreateRoomUseCase {

    private final RoomRepository roomRepository;

    public CreateRoomUseCase(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional
    public Room execute(CreateRoomCommand command) {
        Room room = Room.create(command.name(), command.category());
        if (roomRepository.existsByNormalizedName(room.getName())) {
            throw new RoomNameAlreadyExistsException();
        }
        return roomRepository.save(room);
    }
}
