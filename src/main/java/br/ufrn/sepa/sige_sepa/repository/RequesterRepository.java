package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RequesterRepository extends JpaRepository<Requester, UUID> {
    Optional<Requester> findByAccount_Id(UUID accountId);
}
