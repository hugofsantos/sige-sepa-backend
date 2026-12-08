package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.exception.ResourceNotFoundException;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import br.ufrn.sepa.sige_sepa.usecase.command.MarkRequesterRegularCommand;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MarkRequesterRegularUseCase {

    private final RequesterRepository requesterRepository;

    public MarkRequesterRegularUseCase(RequesterRepository requesterRepository) {
        this.requesterRepository = requesterRepository;
    }

    @Transactional
    public Requester execute(MarkRequesterRegularCommand command) {
        Requester requester = requesterRepository.findById(command.requesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));
        requester.markAsRegular();
        return requesterRepository.save(requester);
    }
}
