package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.RoomType;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.exception.BadRequestException;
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

    @Override
    public Bed create(Bed bed) {
        if (bed.getRoom() == null) {
            throw new BadRequestException("Room is required for bed creation");
        }
        enforceRoomCapacityForCreate(bed.getRoom());

        if (bed.getStatus() == null) {
            bed.setStatus(BedStatus.FREE);
        }
        return repository.save(bed);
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

        if (bed.getRoom() == null) {
            throw new BadRequestException("Room is required for bed update");
        }
        enforceRoomCapacityForUpdate(bed.getRoom(), existing.getId());

        existing.setLabel(bed.getLabel());
        existing.setStatus(bed.getStatus() != null ? bed.getStatus() : BedStatus.FREE);
        existing.setX(bed.getX());
        existing.setY(bed.getY());
        existing.setWidth(bed.getWidth());
        existing.setHeight(bed.getHeight());
        existing.setRoom(bed.getRoom());

        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }

    private void enforceRoomCapacityForCreate(Room room) {
        RoomType type = room.getType();
        int maxByType = type != null ? type.getMaxBeds() : -1;
        Integer capacity = room.getCapacity();

        if (type == RoomType.OR) {
            throw new BadRequestException("Operating Rooms (OR) cannot have beds");
        }

        long currentBeds = repository.countByRoom(room);

        if (maxByType != -1 && currentBeds >= maxByType) {
            throw new BadRequestException(type + " rooms are limited to " + maxByType + " bed(s)");
        }

        if (capacity != null && currentBeds >= capacity) {
            throw new BadRequestException("Room is at full capacity. Maximum beds allowed: " + capacity);
        }
    }

    private void enforceRoomCapacityForUpdate(Room room, UUID bedId) {
        RoomType type = room.getType();
        int maxByType = type != null ? type.getMaxBeds() : -1;
        Integer capacity = room.getCapacity();

        if (type == RoomType.OR) {
            throw new BadRequestException("Operating Rooms (OR) cannot have beds");
        }

        long bedsExcludingCurrent = repository.countByRoomAndIdNot(room, bedId);

        if (maxByType != -1 && bedsExcludingCurrent >= maxByType) {
            throw new BadRequestException(type + " rooms are limited to " + maxByType + " bed(s)");
        }

        if (capacity != null && bedsExcludingCurrent >= capacity) {
            throw new BadRequestException("Room is at full capacity. Maximum beds allowed: " + capacity);
        }
    }
}