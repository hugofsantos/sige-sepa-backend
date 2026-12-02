package br.ufrn.sepa.sige_sepa.usecase;

import br.ufrn.sepa.sige_sepa.domain.Reservation;
import br.ufrn.sepa.sige_sepa.domain.ReservationStatus;
import br.ufrn.sepa.sige_sepa.domain.Room;
import br.ufrn.sepa.sige_sepa.domain.RoomCategory;
import br.ufrn.sepa.sige_sepa.exception.DomainValidationException;
import br.ufrn.sepa.sige_sepa.repository.ReservationRepository;
import br.ufrn.sepa.sige_sepa.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckRoomAvailabilityUseCaseTest {

    private static final UUID ROOM_ID = UUID.randomUUID();
    private static final LocalDate DATE = LocalDate.of(2026, 12, 2);
    private static final LocalTime START = LocalTime.of(9, 0);

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private Reservation conflictingReservation;

    private CheckRoomAvailabilityUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CheckRoomAvailabilityUseCase(roomRepository, reservationRepository);
        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(Room.create("Sala 1", RoomCategory.ATENDIMENTO)));
    }

    @Test
    void defaultsToFiftyMinutesAndIgnoresNonApprovedReservations() {
        when(reservationRepository
                .findAllByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                        ROOM_ID, DATE, ReservationStatus.APPROVED,
                        LocalTime.of(9, 50), START))
                .thenReturn(List.of());

        var result = useCase.execute(ROOM_ID, DATE, START, null);

        assertTrue(result.isAvailable());
        assertEquals(LocalTime.of(9, 50), result.endTime());
        verify(reservationRepository)
                .findAllByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                        ROOM_ID, DATE, ReservationStatus.APPROVED,
                        LocalTime.of(9, 50), START);
    }

    @Test
    void returnsOnlyApprovedOverlappingReservationsAsConflicts() {
        when(reservationRepository
                .findAllByRoom_IdAndDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                        ROOM_ID, DATE, ReservationStatus.APPROVED,
                        LocalTime.of(10, 0), START))
                .thenReturn(List.of(conflictingReservation));

        var result = useCase.execute(ROOM_ID, DATE, START, LocalTime.of(10, 0));

        assertFalse(result.isAvailable());
        assertEquals(List.of(conflictingReservation), result.conflicts());
    }

    @Test
    void rejectsEndTimeThatIsNotAfterStartTime() {
        assertThrows(DomainValidationException.class,
                () -> useCase.execute(ROOM_ID, DATE, START, START));
    }
}
