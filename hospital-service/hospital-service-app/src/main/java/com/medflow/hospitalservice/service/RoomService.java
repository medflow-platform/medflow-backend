package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.entity.Room;

import java.util.List;
import java.util.UUID;

public interface RoomService {

    Room create(Room room);

    List<Room> getAll();

    List<Room> getByHospital(UUID hospitalId);

    List<Room> getByDepartment(UUID departmentId);

    List<Room> getByFloor(UUID floorId);

    Room getById(UUID id);

    Room update(UUID id, Room room);

    void delete(UUID id);
}