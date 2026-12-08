package br.ufrn.sepa.sige_sepa.controller;

import br.ufrn.sepa.sige_sepa.controller.dto.GrantExceptionRequest;
import br.ufrn.sepa.sige_sepa.controller.dto.RequesterRegularityResponse;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.usecase.GrantRegularityExceptionUseCase;
import br.ufrn.sepa.sige_sepa.usecase.MarkRequesterPendingUseCase;
import br.ufrn.sepa.sige_sepa.usecase.MarkRequesterRegularUseCase;
import br.ufrn.sepa.sige_sepa.usecase.command.GrantRegularityExceptionCommand;
import br.ufrn.sepa.sige_sepa.usecase.command.MarkRequesterPendingCommand;
import br.ufrn.sepa.sige_sepa.usecase.command.MarkRequesterRegularCommand;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/requesters")
public class RequesterController {

    private final MarkRequesterRegularUseCase markRequesterRegularUseCase;
    private final MarkRequesterPendingUseCase markRequesterPendingUseCase;
    private final GrantRegularityExceptionUseCase grantRegularityExceptionUseCase;

    public RequesterController(
            MarkRequesterRegularUseCase markRequesterRegularUseCase,
            MarkRequesterPendingUseCase markRequesterPendingUseCase,
            GrantRegularityExceptionUseCase grantRegularityExceptionUseCase) {
        this.markRequesterRegularUseCase = markRequesterRegularUseCase;
        this.markRequesterPendingUseCase = markRequesterPendingUseCase;
        this.grantRegularityExceptionUseCase = grantRegularityExceptionUseCase;
    }

    @PostMapping("/{id}/regularity/regular")
    public ResponseEntity<RequesterRegularityResponse> markAsRegular(@PathVariable UUID id) {
        Requester requester = markRequesterRegularUseCase.execute(new MarkRequesterRegularCommand(id));
        return ResponseEntity.ok(RequesterRegularityResponse.from(requester));
    }

    @PostMapping("/{id}/regularity/pending")
    public ResponseEntity<RequesterRegularityResponse> markAsPending(@PathVariable UUID id) {
        Requester requester = markRequesterPendingUseCase.execute(new MarkRequesterPendingCommand(id));
        return ResponseEntity.ok(RequesterRegularityResponse.from(requester));
    }

    @PostMapping("/{id}/regularity/exception")
    public ResponseEntity<RequesterRegularityResponse> grantException(
            @PathVariable UUID id,
            @Valid @RequestBody GrantExceptionRequest request) {
        Requester requester = grantRegularityExceptionUseCase.execute(
                new GrantRegularityExceptionCommand(id, request.observation()));
        return ResponseEntity.ok(RequesterRegularityResponse.from(requester));
    }
}
