package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RequesterRepository extends JpaRepository<Requester, UUID> {
}
