package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.service.BedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BedServiceImpl implements BedService {

    private final BedRepository repository;
    private final com.medflow.hospitalservice.repository.RoomRepository roomRepository;

    @Override
    public Bed create(Bed bed) {
        if (bed.getStatus() == null) {
            bed.setStatus(BedStatus.FREE);
        }
        Bed saved = repository.save(bed);
        syncRoomCapacity(saved.getRoom());
        return saved;
    }

    @Override
    public List<Bed> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Bed> getByRoom(Room room) {
        return repository.findByRoom(room);
    }

    @Override
    public Bed getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found with id: " + id));
    }

    @Override
    public Bed update(UUID id, Bed bed) {
        Bed existing = getById(id);
        Room oldRoom = existing.getRoom();
        
        existing.setBedNumber(bed.getBedNumber());
        existing.setStatus(bed.getStatus() != null ? bed.getStatus() : BedStatus.FREE);
        existing.setX(bed.getX());
        existing.setY(bed.getY());
        existing.setWidth(bed.getWidth());
        existing.setHeight(bed.getHeight());
        existing.setRoom(bed.getRoom());
        
        Bed saved = repository.save(existing);
        
        // Sync both rooms if changed
        syncRoomCapacity(saved.getRoom());
        if (oldRoom != null && !oldRoom.getId().equals(saved.getRoom().getId())) {
            syncRoomCapacity(oldRoom);
        }
        
        return saved;
    }

    @Override
    public void delete(UUID id) {
        Bed bed = getById(id);
        Room room = bed.getRoom();
        repository.deleteById(id);
        syncRoomCapacity(room);
    }

    private void syncRoomCapacity(Room room) {
        if (room != null) {
            long count = repository.countByRoom(room);
            room.setCapacity((int) count);
            roomRepository.save(room);
        }
    }
}