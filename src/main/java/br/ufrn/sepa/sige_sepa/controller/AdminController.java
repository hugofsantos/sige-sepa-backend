package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.controller.dto.AccountResponse;
import br.ufrn.sepa.sige_sepa.controller.dto.CreateStaffAccountRequest;
import br.ufrn.sepa.sige_sepa.usecase.CreateStaffAccountUseCase;
import br.ufrn.sepa.sige_sepa.usecase.command.CreateStaffAccountCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/accounts")
public class AdminController {

    private final CreateStaffAccountUseCase createStaffAccountUseCase;

    public AdminController(CreateStaffAccountUseCase createStaffAccountUseCase) {
        this.createStaffAccountUseCase = createStaffAccountUseCase;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody CreateStaffAccountRequest request) {
        AccountResponse response = AccountResponse.from(createStaffAccountUseCase.execute(
                new CreateStaffAccountCommand(request.email(), request.password(), request.role())));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
