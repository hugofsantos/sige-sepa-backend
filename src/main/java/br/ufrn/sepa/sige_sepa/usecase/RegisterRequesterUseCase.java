package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.exception.EmailAlreadyRegisteredException;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.RegisterRequesterCommand;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
public class RegisterRequesterUseCase {

    private final AccountRepository accountRepository;
    private final RequesterRepository requesterRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterRequesterUseCase(
            AccountRepository accountRepository,
            RequesterRepository requesterRepository,
            PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.requesterRepository = requesterRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Requester execute(RegisterRequesterCommand command) {
        if (command == null || command.password() == null || command.password().length() < 8) {
            throw new DomainValidationException("A senha deve ter pelo menos 8 caracteres.");
        }
        if (command.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DomainValidationException("A senha deve ter no máximo 72 bytes.");
        }

        Account account = Account.create(
                command.email(),
                passwordEncoder.encode(command.password()),
                Role.REQUESTER);
        if (accountRepository.existsByEmail(account.getEmail())) {
            throw new EmailAlreadyRegisteredException();
        }

        Account savedAccount = accountRepository.saveAndFlush(account);
        Requester requester = Requester.create(command.fullName(), command.affiliation(), savedAccount);
        return requesterRepository.save(requester);
    }
}
