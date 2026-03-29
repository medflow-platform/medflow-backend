package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BedRepository extends JpaRepository<Bed, UUID> {
    List<Bed> findByRoom(Room room);

    long countByRoom(Room room);

    long countByRoomAndIdNot(Room room, UUID id);

    long countByRoomIn(List<Room> rooms);

    long countByRoomInAndStatus(List<Room> rooms, BedStatus status);
}
