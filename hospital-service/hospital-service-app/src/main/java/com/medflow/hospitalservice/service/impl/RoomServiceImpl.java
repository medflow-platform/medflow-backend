package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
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
}