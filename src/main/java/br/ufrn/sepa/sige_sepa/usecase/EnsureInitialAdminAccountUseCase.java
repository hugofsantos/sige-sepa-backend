package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class EnsureInitialAdminAccountUseCase {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public EnsureInitialAdminAccountUseCase(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public boolean execute(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "INITIAL_ADMIN_EMAIL e INITIAL_ADMIN_PASSWORD devem ser configurados juntos.");
        }

        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmail(normalizedEmail)) {
            return false;
        }
        validatePassword(password);

        Account account = Account.create(
                normalizedEmail,
                passwordEncoder.encode(password),
                Role.ADMIN);
        accountRepository.saveAndFlush(account);
        return true;
    }

    private void validatePassword(String password) {
        if (password.length() < 8) {
            throw new DomainValidationException("A senha inicial do ADMIN deve ter pelo menos 8 caracteres.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DomainValidationException("A senha inicial do ADMIN deve ter no máximo 72 bytes.");
        }
    }
}
