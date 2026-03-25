package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.exception.BadRequestException;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository repository;
    private final BedRepository bedRepository;

    @Override
    public Room create(Room room) {
        validateCapacity(room.getCapacity());
        return repository.save(room);
    }

    @Override
    public List<Room> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Room> getByHospital(Hospital hospital) {
        return repository.findByHospital(hospital);
    }

    @Override
    public List<Room> getByDepartment(Department department) {
        return repository.findByDepartment(department);
    }

    @Override
    public List<Room> getByFloor(Floor floor) {
        return repository.findByFloor(floor);
    }

    @Override
    public Room getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    @Override
    public Room update(UUID id, Room room) {
        Room existing = getById(id);

        validateCapacity(room.getCapacity());
        long currentBeds = bedRepository.countByRoom(existing);
        if (room.getCapacity() < currentBeds) {
            throw new BadRequestException("Room capacity cannot be less than current bed count: " + currentBeds);
        }

        existing.setRoomNumber(room.getRoomNumber());
        existing.setCapacity(room.getCapacity());
        existing.setType(room.getType());
        existing.setStatus(room.getStatus());
        existing.setX(room.getX());
        existing.setY(room.getY());
        existing.setWidth(room.getWidth());
        existing.setHeight(room.getHeight());
        existing.setDepartment(room.getDepartment());
        existing.setFloor(room.getFloor());
        existing.setHospital(room.getHospital());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }

    private void validateCapacity(Integer capacity) {
        if (capacity == null || capacity < 1) {
            throw new BadRequestException("Room capacity must be at least 1");
        }
    }
}