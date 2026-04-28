package com.medflow.hospitalservice.repository.projection;

import com.medflow.hospitalservice.entity.enums.StaffRole;

import java.util.UUID;

// This projection interface is used to retrieve combined data 
// about staff and their room assignments in a single query.
public interface GlobalAssignmentRowProjection {

    UUID getStaffId();

    String getStaffFirstName();

    String getStaffLastName();

    StaffRole getStaffRole();

    UUID getStaffDepartmentId();

    String getStaffDepartmentName();

    UUID getRoomId();

    String getRoomNumber();

    UUID getRoomDepartmentId();

    String getRoomDepartmentName();

    Integer getRoomCapacity();
}
