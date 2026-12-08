package br.ufrn.sepa.sige_sepa.usecase.command;

import br.ufrn.sepa.sige_sepa.domain.RoomCategory;

public record CreateRoomCommand(String name, RoomCategory category) {
}
