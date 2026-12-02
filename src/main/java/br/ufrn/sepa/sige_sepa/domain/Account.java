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

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Table(name = "accounts")
public class Account {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean active;

    protected Account() {
    }

    private Account(String email, String passwordHash, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = true;
    }

    public static Account create(String email, String passwordHash, Role role) {
        String normalizedEmail = requireEmail(email);
        String normalizedPasswordHash = requireText(passwordHash, "O hash da senha", 100);
        if (role == null) {
            throw new DomainValidationException("O perfil da conta é obrigatório.");
        }
        return new Account(normalizedEmail, normalizedPasswordHash, role);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    private static String requireEmail(String value) {
        String normalized = requireText(value, "O e-mail", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new DomainValidationException("O e-mail informado é inválido.");
        }
        return normalized;
    }

    private static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(fieldName + " é obrigatório.");
        }
        String normalized = value.strip();
        if (normalized.length() > maxLength) {
            throw new DomainValidationException(
                    fieldName + " deve ter no máximo " + maxLength + " caracteres.");
        }
        return normalized;
    }
}
