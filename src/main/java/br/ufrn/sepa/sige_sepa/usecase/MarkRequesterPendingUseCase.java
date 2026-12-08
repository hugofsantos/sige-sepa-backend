package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.MarkRequesterPendingCommand;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MarkRequesterPendingUseCase {

    private final RequesterRepository requesterRepository;

    public MarkRequesterPendingUseCase(RequesterRepository requesterRepository) {
        this.requesterRepository = requesterRepository;
    }

    @Transactional
    public Requester execute(MarkRequesterPendingCommand command) {
        Requester requester = requesterRepository.findById(command.requesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));
        requester.markAsPending();
        return requesterRepository.save(requester);
    }
}
