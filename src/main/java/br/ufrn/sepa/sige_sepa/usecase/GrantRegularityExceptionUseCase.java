package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.GrantRegularityExceptionCommand;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GrantRegularityExceptionUseCase {

    private final RequesterRepository requesterRepository;

    public GrantRegularityExceptionUseCase(RequesterRepository requesterRepository) {
        this.requesterRepository = requesterRepository;
    }

    @Transactional
    public Requester execute(GrantRegularityExceptionCommand command) {
        Requester requester = requesterRepository.findById(command.requesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));
        requester.grantException(command.observation());
        return requesterRepository.save(requester);
    }
}
