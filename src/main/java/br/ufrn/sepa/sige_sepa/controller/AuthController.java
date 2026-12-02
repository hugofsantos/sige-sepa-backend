package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.controller.dto.LoginRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.LoginResponse;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RegisterRequesterResponse;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.usecase.LoginUseCase;
import br.ufrn.sepa.sige_sepa.usecase.RegisterRequesterUseCase;
import br.ufrn.sepa.sige_sepa.usecase.command.LoginCommand;
import br.ufrn.sepa.sige_sepa.usecase.command.RegisterRequesterCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterRequesterUseCase registerRequesterUseCase;
    private final LoginUseCase loginUseCase;

    public AuthController(
            RegisterRequesterUseCase registerRequesterUseCase,
            LoginUseCase loginUseCase) {
        this.registerRequesterUseCase = registerRequesterUseCase;
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterRequesterResponse> register(
            @Valid @RequestBody RegisterRequesterRequest request) {
        Requester requester = registerRequesterUseCase.execute(new RegisterRequesterCommand(
                request.fullName(),
                request.email(),
                request.password(),
                request.affiliation()));
        return ResponseEntity.status(HttpStatus.CREATED).body(RegisterRequesterResponse.from(requester));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(LoginResponse.from(
                loginUseCase.execute(new LoginCommand(request.email(), request.password()))));
    }
}
