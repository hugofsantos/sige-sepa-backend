package br.ufrn.sepa.sige_sepa.integration;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@TestConfiguration(proxyBeanMethods = false)
public class ReservationConcurrencyTestConfiguration {

    @Bean
    ReservationConcurrencyUpdater reservationConcurrencyUpdater(ReservationRepository repository) {
        return new ReservationConcurrencyUpdater(repository);
    }

    public static class ReservationConcurrencyUpdater {

        private final ReservationRepository repository;

        public ReservationConcurrencyUpdater(ReservationRepository repository) {
            this.repository = repository;
        }

        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void approve(UUID reservationId) {
            Reservation reservation = repository.findById(reservationId).orElseThrow();
            reservation.approve();
            repository.saveAndFlush(reservation);
        }
    }

    @RestController
    public static class ReservationConcurrencyTestController {

        private final ReservationRepository repository;
        private final ReservationConcurrencyUpdater updater;

        public ReservationConcurrencyTestController(ReservationRepository repository,
                                                     ReservationConcurrencyUpdater updater) {
            this.repository = repository;
            this.updater = updater;
        }

        @Transactional
        @PostMapping("/__test/reservations/{id}/stale-update")
        ResponseEntity<Void> createOptimisticLockConflict(@PathVariable UUID id) {
            Reservation staleReservation = repository.findById(id).orElseThrow();
            updater.approve(id);
            staleReservation.cancel("Atualização concorrente");
            repository.saveAndFlush(staleReservation);
            return ResponseEntity.noContent().build();
        }
    }
}
