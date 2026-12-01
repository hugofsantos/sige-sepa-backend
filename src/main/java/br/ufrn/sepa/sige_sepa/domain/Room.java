package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomCategory category;

    protected Room() {
    }

    private Room(String name, RoomCategory category) {
        this.name = name;
        this.category = category;
    }

    public static Room create(String name, RoomCategory category) {
        if (name == null || name.isBlank()) {
            throw new DomainValidationException("O nome da sala é obrigatório.");
        }
        String normalizedName = name.strip();
        if (normalizedName.length() > 100) {
            throw new DomainValidationException("O nome da sala deve ter no máximo 100 caracteres.");
        }
        if (category == null) {
            throw new DomainValidationException("A categoria da sala é obrigatória.");
        }
        return new Room(normalizedName, category);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RoomCategory getCategory() {
        return category;
    }
}
