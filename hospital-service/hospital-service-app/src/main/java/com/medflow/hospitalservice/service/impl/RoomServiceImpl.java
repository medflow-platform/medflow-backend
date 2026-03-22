package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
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

    @Override
    public Room create(Room room) {
        return repository.save(room);
    }

    @Override
    public List<Room> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Room> getByHospital(UUID hospitalId) {
        return repository.findByHospitalId(hospitalId);
    }

    @Override
    public List<Room> getByDepartment(UUID departmentId) {
        return repository.findByDepartmentId(departmentId);
    }

    @Override
    public List<Room> getByFloor(UUID floorId) {
        return repository.findByFloorId(floorId);
    }

    @Override
    public Room getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    @Override
    public Room update(UUID id, Room room) {
        Room existing = getById(id);
        existing.setRoomNumber(room.getRoomNumber());
        existing.setCapacity(room.getCapacity());
        existing.setType(room.getType());
        existing.setStatus(room.getStatus());
        existing.setDepartmentId(room.getDepartmentId());
        existing.setFloorId(room.getFloorId());
        existing.setHospitalId(room.getHospitalId());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}