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

    @Override
    public Bed create(Bed bed) {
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
        existing.setBedNumber(bed.getBedNumber());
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
}