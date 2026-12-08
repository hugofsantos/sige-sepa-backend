package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Requester;
import br.ufrn.sepa.sige_sepa.domain.RegularityStatus;
import br.ufrn.sepa.sige_sepa.domain.RequesterAffiliation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RequesterRepository extends JpaRepository<Requester, UUID> {
    Optional<Requester> findByAccount_Id(UUID accountId);

    @EntityGraph(attributePaths = "account")
    @Query("""
            select requester
            from Requester requester
            where (:search is null
                   or lower(requester.fullName) like lower(concat('%', :search, '%'))
                   or lower(requester.account.email) like lower(concat('%', :search, '%')))
              and (:regularityStatus is null or requester.regularityStatus = :regularityStatus)
              and (:affiliation is null or requester.affiliation = :affiliation)
            order by lower(requester.fullName), requester.id
            """)
    List<Requester> findAllFiltered(
            @Param("search") String search,
            @Param("regularityStatus") RegularityStatus regularityStatus,
            @Param("affiliation") RequesterAffiliation affiliation);
}
