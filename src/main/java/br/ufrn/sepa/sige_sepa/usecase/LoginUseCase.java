package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Account;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.Role;
import br.ufrn.sepa.sige_sepa.exception.InvalidCredentialsException;
import br.ufrn.sepa.sige_sepa.repository.AccountRepository;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.security.JwtTokenProvider;
import br.ufrn.sepa.sige_sepa.usecase.command.LoginCommand;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Component
public class LoginUseCase {

    private final AccountRepository accountRepository;
    private final RequesterRepository requesterRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public LoginUseCase(
            AccountRepository accountRepository,
            RequesterRepository requesterRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider) {
        this.accountRepository = accountRepository;
        this.requesterRepository = requesterRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional(readOnly = true)
    public LoginResult execute(LoginCommand command) {
        if (command.email() == null || command.email().isBlank()
                || command.password() == null
                || command.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException();
        }

        String email = command.email().strip().toLowerCase(Locale.ROOT);
        Account account = accountRepository.findByEmail(email)
                .filter(Account::isActive)
                .filter(candidate -> passwordEncoder.matches(command.password(), candidate.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        UUID requesterId = account.getRole() == Role.REQUESTER
                ? requesterRepository.findByAccount_Id(account.getId())
                        .map(Requester::getId)
                        .orElseThrow(() -> new IllegalStateException(
                                "A conta de solicitante não está vinculada a um solicitante cadastrado."))
                : null;
        String token = jwtTokenProvider.issueToken(account, requesterId);
        return new LoginResult(
                token,
                jwtTokenProvider.getExpirationSeconds(),
                account.getId(),
                account.getRole(),
                requesterId);
    }
}
