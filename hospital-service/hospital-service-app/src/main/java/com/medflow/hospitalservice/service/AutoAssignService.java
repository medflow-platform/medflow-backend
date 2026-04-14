package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AutoAssignResultDTO;

import java.util.UUID;

/**
 * Service interface for automatic staff-to-room assignment using Python
 * optimization engine
 */
public interface AutoAssignService {

    /**
     * Execute automatic staff assignment for all rooms in a hospital
     * 
     * @param hospitalId the ID of the hospital
     * @return AutoAssignResultDTO containing assignments and status
     */
    AutoAssignResultDTO autoAssignStaffToRooms(UUID hospitalId);

    /**
     * Execute automatic staff assignment for a single room in a hospital.
     *
     * @param hospitalId the ID of the hospital
     * @param roomId     the target room ID
     * @return AutoAssignResultDTO containing assignments and status
     */
    AutoAssignResultDTO autoAssignStaffToRoom(UUID hospitalId, UUID roomId);
}
