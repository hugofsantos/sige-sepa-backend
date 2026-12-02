package br.ufrn.sepa.sige_sepa.domain;

import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.InvalidStateTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "requesters")
public class Requester {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequesterAffiliation affiliation;

    @Enumerated(EnumType.STRING)
    @Column(name = "regularity_status", nullable = false, length = 20)
    private RegularityStatus regularityStatus;

    @Column(name = "regularity_exception", nullable = false)
    private boolean regularityException;

    @Column(name = "exception_observation", length = 500)
    private String exceptionObservation;

    @OneToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    protected Requester() {
    }

    private Requester(String fullName, RequesterAffiliation affiliation, Account account) {
        this.fullName = fullName;
        this.affiliation = affiliation;
        this.account = account;
        this.regularityStatus = RegularityStatus.REGULAR;
        this.regularityException = false;
        this.exceptionObservation = null;
    }

    public static Requester create(String fullName, RequesterAffiliation affiliation, Account account) {
        String normalizedName = requireText(fullName, "O nome do solicitante", 150);
        if (affiliation == null) {
            throw new DomainValidationException("O vínculo do solicitante é obrigatório.");
        }
        if (account == null || account.getRole() != Role.REQUESTER) {
            throw new DomainValidationException("A conta vinculada deve ter o perfil de solicitante.");
        }
        return new Requester(normalizedName, affiliation, account);
    }

    public void markAsPending() {
        this.regularityStatus = RegularityStatus.PENDENTE;
        this.regularityException = false;
        this.exceptionObservation = null;
    }

    public void markAsRegular() {
        this.regularityStatus = RegularityStatus.REGULAR;
        this.regularityException = false;
        this.exceptionObservation = null;
    }

    public void grantException(String observation) {
        if (regularityStatus != RegularityStatus.PENDENTE) {
            throw new InvalidStateTransitionException(
                    "A exceção de regularidade só pode ser concedida a um solicitante pendente.");
        }
        this.exceptionObservation = requireText(observation, "A observação da exceção", 500);
        this.regularityException = true;
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public RequesterAffiliation getAffiliation() {
        return affiliation;
    }

    public RegularityStatus getRegularityStatus() {
        return regularityStatus;
    }

    public boolean isRegularityException() {
        return regularityException;
    }

    public boolean isEligibleForReservationApproval() {
        return regularityStatus == RegularityStatus.REGULAR
                || (regularityStatus == RegularityStatus.PENDENTE
                && regularityException
                && exceptionObservation != null
                && !exceptionObservation.isBlank());
    }

    public String getExceptionObservation() {
        return exceptionObservation;
    }

    public Account getAccount() {
        return account;
    }

    private static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(fieldName + " é obrigatório.");
        }
        String normalizedValue = value.strip();
        if (normalizedValue.length() > maxLength) {
            throw new DomainValidationException(
                    fieldName + " deve ter no máximo " + maxLength + " caracteres.");
        }
        return normalizedValue;
    }
}
