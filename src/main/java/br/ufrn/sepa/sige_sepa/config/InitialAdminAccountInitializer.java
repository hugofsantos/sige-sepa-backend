package br.ufrn.sepa.sige_sepa.config;

import br.ufrn.sepa.sige_sepa.usecase.EnsureInitialAdminAccountUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class InitialAdminAccountInitializer implements ApplicationRunner {

    private final EnsureInitialAdminAccountUseCase ensureInitialAdminAccountUseCase;
    private final String email;
    private final String password;

    public InitialAdminAccountInitializer(
            EnsureInitialAdminAccountUseCase ensureInitialAdminAccountUseCase,
            @Value("${app.initial-admin.email:}") String email,
            @Value("${app.initial-admin.password:}") String password) {
        this.ensureInitialAdminAccountUseCase = ensureInitialAdminAccountUseCase;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if ((email == null || email.isBlank()) && (password == null || password.isBlank())) {
            return;
        }
        ensureInitialAdminAccountUseCase.execute(email, password);
    }
}
