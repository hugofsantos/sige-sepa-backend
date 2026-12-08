package br.ufrn.sepa.sige_sepa.exception;

public class RoomNameAlreadyExistsException extends RuntimeException {
    public RoomNameAlreadyExistsException() {
        super("Já existe uma sala cadastrada com esse nome.");
    }
}
