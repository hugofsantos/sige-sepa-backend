package br.ufrn.sepa.sige_sepa.repository;

import br.ufrn.sepa.sige_sepa.domain.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface RoomRepository extends JpaRepository<Room, UUID> {

    @Query("""
            select case when count(room) > 0 then true else false end
            from Room room
            where lower(trim(room.name)) = lower(trim(:name))
            """)
    boolean existsByNormalizedName(@Param("name") String name);
}
