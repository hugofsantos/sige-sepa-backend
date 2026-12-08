package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.RegularityStatus;
import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import br.ufrn.sepa.sige_sepa.repository.RequesterRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class ListRequestersUseCase {

    private final RequesterRepository requesterRepository;

    public ListRequestersUseCase(RequesterRepository requesterRepository) {
        this.requesterRepository = requesterRepository;
    }

    @Transactional(readOnly = true)
    public List<Requester> execute(
            String search, RegularityStatus regularityStatus, RequesterAffiliation affiliation) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.strip();
        return requesterRepository.findAllFiltered(normalizedSearch, regularityStatus, affiliation);
    }
}
