package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.exception.EmailAlreadyRegisteredException;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.CreateStaffAccountCommand;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
public class CreateStaffAccountUseCase {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public CreateStaffAccountUseCase(AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Account execute(CreateStaffAccountCommand command) {
        if (command.role() != Role.RECEPTIONIST && command.role() != Role.REGISTRAR) {
            throw new DomainValidationException("O perfil deve ser RECEPTIONIST ou REGISTRAR.");
        }
        validatePassword(command.password());

        Account account = Account.create(
                command.email(),
                passwordEncoder.encode(command.password()),
                command.role());
        if (accountRepository.existsByEmail(account.getEmail())) {
            throw new EmailAlreadyRegisteredException();
        }
        return accountRepository.saveAndFlush(account);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new DomainValidationException("A senha deve ter pelo menos 8 caracteres.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DomainValidationException("A senha deve ter no máximo 72 bytes.");
        }
    }
}
