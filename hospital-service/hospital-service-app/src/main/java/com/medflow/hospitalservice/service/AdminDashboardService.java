package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AdminDashboardHospitalSummary;
import com.medflow.hospitalservice.dto.AdminDashboardOverviewResponse;
import com.medflow.hospitalservice.dto.AdminDashboardRecentStaffItem;
import com.medflow.hospitalservice.dto.AdminStaffListItem;
import com.medflow.hospitalservice.dto.AdminStaffListResponse;
import com.medflow.hospitalservice.dto.AdminDepartmentListItem;
import com.medflow.hospitalservice.dto.AdminDepartmentListResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.DepartmentRepository;
import com.medflow.hospitalservice.repository.HospitalRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private static final String ADMIN_ROLE = "ADMIN";

    private final HospitalRepository hospitalRepository;
    private final StaffRepository staffRepository;
    private final DepartmentRepository departmentRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;

    public AdminDashboardOverviewResponse getOverview(String systemRole, UUID requesterHospitalId,
            UUID requestedHospitalId) {
        boolean isAdmin = ADMIN_ROLE.equalsIgnoreCase(systemRole);

        if (isAdmin) {
            if (requestedHospitalId != null) {
                return buildSingleHospitalOverview(requestedHospitalId, false);
            }
            return buildGlobalOverview();
        }

        if (requesterHospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        if (requestedHospitalId != null && !requesterHospitalId.equals(requestedHospitalId)) {
            throw new SecurityException("Hospital filter is not allowed for this user.");
        }

        return buildSingleHospitalOverview(requesterHospitalId, false);
    }

    private AdminDashboardOverviewResponse buildGlobalOverview() {
        List<Hospital> hospitals = hospitalRepository.findAll();
        List<Staff> allStaff = staffRepository.findAll();

        Map<UUID, String> hospitalNameById = hospitals.stream()
                .collect(Collectors.toMap(Hospital::getId, hospital -> safeName(hospital.getName())));

        List<AdminDashboardHospitalSummary> summaries = hospitals.stream()
                .map(hospital -> AdminDashboardHospitalSummary.builder()
                        .hospitalId(hospital.getId())
                        .hospitalName(safeName(hospital.getName()))
                        .staffCount(staffRepository.countByHospitalId(hospital.getId()))
                        .departmentCount(departmentRepository.countByHospitalId(hospital.getId()))
                        .roomCount(roomRepository.countByHospitalId(hospital.getId()))
                        .bedCount(bedRepository.countByRoom_HospitalId(hospital.getId()))
                        .build())
                .sorted(Comparator.comparing(AdminDashboardHospitalSummary::getHospitalName,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();

        return AdminDashboardOverviewResponse.builder()
                .globalScope(true)
                .selectedHospitalId(null)
                .selectedHospitalName("All hospitals")
                .totalHospitals(hospitals.size())
                .totalStaff(allStaff.size())
                .activeStaff(allStaff.stream().filter(staff -> staff.getStatus() == StaffStatus.ACTIVE).count())
                .totalDepartments(departmentRepository.count())
                .totalRooms(roomRepository.count())
                .totalBeds(bedRepository.count())
                .hospitals(summaries)
                .recentStaff(toRecentStaffItems(allStaff, hospitalNameById))
                .build();
    }

    private AdminDashboardOverviewResponse buildSingleHospitalOverview(UUID hospitalId, boolean globalScope) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

        List<Staff> staff = staffRepository.findByHospitalId(hospitalId);
        String hospitalName = safeName(hospital.getName());
        Map<UUID, String> hospitalNameById = Map.of(hospitalId, hospitalName);

        AdminDashboardHospitalSummary summary = AdminDashboardHospitalSummary.builder()
                .hospitalId(hospitalId)
                .hospitalName(hospitalName)
                .staffCount(staff.size())
                .departmentCount(departmentRepository.countByHospitalId(hospitalId))
                .roomCount(roomRepository.countByHospitalId(hospitalId))
                .bedCount(bedRepository.countByRoom_HospitalId(hospitalId))
                .build();

        return AdminDashboardOverviewResponse.builder()
                .globalScope(globalScope)
                .selectedHospitalId(hospitalId)
                .selectedHospitalName(hospitalName)
                .totalHospitals(1)
                .totalStaff(staff.size())
                .activeStaff(staff.stream().filter(item -> item.getStatus() == StaffStatus.ACTIVE).count())
                .totalDepartments(summary.getDepartmentCount())
                .totalRooms(summary.getRoomCount())
                .totalBeds(summary.getBedCount())
                .hospitals(List.of(summary))
                .recentStaff(toRecentStaffItems(staff, hospitalNameById))
                .build();
    }

    private List<AdminDashboardRecentStaffItem> toRecentStaffItems(List<Staff> staff,
            Map<UUID, String> hospitalNameById) {
        Function<Staff, String> hospitalNameResolver = member -> {
            if (member.getHospital() == null || member.getHospital().getId() == null) {
                return "Hospital";
            }
            return hospitalNameById.getOrDefault(member.getHospital().getId(), "Hospital");
        };

        return staff.stream()
                .sorted(Comparator.comparing(Staff::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .map(member -> AdminDashboardRecentStaffItem.builder()
                        .staffId(member.getId())
                        .userId(member.getUserId())
                        .firstName(member.getFirstName())
                        .lastName(member.getLastName())
                        .role(member.getRole() != null ? member.getRole().name() : "STAFF")
                        .status(member.getStatus() != null ? member.getStatus().name() : "UNKNOWN")
                        .hospitalName(hospitalNameResolver.apply(member))
                        .createdAt(member.getCreatedAt())
                        .build())
                .toList();
    }

    private String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "Hospital";
        }
        return name;
    }

    public AdminStaffListResponse getStaffList(String systemRole, UUID requesterHospitalId, UUID requestedHospitalId) {
        boolean isAdmin = ADMIN_ROLE.equalsIgnoreCase(systemRole);

        if (isAdmin) {
            if (requestedHospitalId != null) {
                return buildSingleHospitalStaffList(requestedHospitalId);
            }
            return buildGlobalStaffList();
        }

        if (requesterHospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        if (requestedHospitalId != null && !requesterHospitalId.equals(requestedHospitalId)) {
            throw new SecurityException("Hospital filter is not allowed for this user.");
        }

        return buildSingleHospitalStaffList(requesterHospitalId);
    }

    private AdminStaffListResponse buildGlobalStaffList() {
        List<Staff> allStaff = staffRepository.findAll();
        Map<UUID, Hospital> hospitalMap = hospitalRepository.findAll().stream()
                .collect(Collectors.toMap(Hospital::getId, Function.identity()));

        List<AdminStaffListItem> items = allStaff.stream()
                .map(staff -> mapStaffToListItem(staff, hospitalMap))
                .sorted(Comparator.comparing(AdminStaffListItem::getLastName)
                        .thenComparing(AdminStaffListItem::getFirstName))
                .toList();

        long activeCount = allStaff.stream()
                .filter(staff -> staff.getStatus() == StaffStatus.ACTIVE)
                .count();

        return AdminStaffListResponse.builder()
                .globalScope(true)
                .selectedHospitalId(null)
                .selectedHospitalName("All hospitals")
                .totalStaff(allStaff.size())
                .activeStaff((int) activeCount)
                .staff(items)
                .build();
    }

    private AdminStaffListResponse buildSingleHospitalStaffList(UUID hospitalId) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

        List<Staff> staff = staffRepository.findByHospitalId(hospitalId);
        Map<UUID, Hospital> hospitalMap = Map.of(hospitalId, hospital);

        List<AdminStaffListItem> items = staff.stream()
                .map(s -> mapStaffToListItem(s, hospitalMap))
                .sorted(Comparator.comparing(AdminStaffListItem::getLastName)
                        .thenComparing(AdminStaffListItem::getFirstName))
                .toList();

        long activeCount = staff.stream()
                .filter(s -> s.getStatus() == StaffStatus.ACTIVE)
                .count();

        return AdminStaffListResponse.builder()
                .globalScope(false)
                .selectedHospitalId(hospitalId)
                .selectedHospitalName(safeName(hospital.getName()))
                .totalStaff(staff.size())
                .activeStaff((int) activeCount)
                .staff(items)
                .build();
    }

    private AdminStaffListItem mapStaffToListItem(Staff staff, Map<UUID, Hospital> hospitalMap) {
        String hospitalName = "Hospital";
        if (staff.getHospital() != null && staff.getHospital().getId() != null) {
            hospitalName = safeName(hospitalMap.get(staff.getHospital().getId()).getName());
        }

        String departmentName = "Unassigned";
        if (staff.getDepartment() != null && staff.getDepartment().getName() != null) {
            departmentName = staff.getDepartment().getName();
        }

        return AdminStaffListItem.builder()
                .staffId(staff.getId())
                .userId(staff.getUserId())
                .firstName(staff.getFirstName())
                .lastName(staff.getLastName())
                .departmentName(departmentName)
                .role(staff.getRole())
                .status(staff.getStatus())
                .hospitalName(hospitalName)
                .shiftSchedule("Full-time")
                .build();
    }

    public AdminDepartmentListResponse getDepartmentList(String systemRole, UUID requesterHospitalId,
            UUID requestedHospitalId) {
        boolean isAdmin = ADMIN_ROLE.equalsIgnoreCase(systemRole);

        if (isAdmin) {
            if (requestedHospitalId != null) {
                return buildSingleHospitalDepartmentList(requestedHospitalId);
            }
            return buildGlobalDepartmentList();
        }

        if (requesterHospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        if (requestedHospitalId != null && !requesterHospitalId.equals(requestedHospitalId)) {
            throw new SecurityException("Hospital filter is not allowed for this user.");
        }

        return buildSingleHospitalDepartmentList(requesterHospitalId);
    }

    private AdminDepartmentListResponse buildGlobalDepartmentList() {
        List<Department> allDepartments = departmentRepository.findAll();
        Map<UUID, Hospital> hospitalMap = hospitalRepository.findAll().stream()
                .collect(Collectors.toMap(Hospital::getId, Function.identity()));

        List<AdminDepartmentListItem> items = allDepartments.stream()
                .map(dept -> mapDepartmentToListItem(dept, hospitalMap))
                .sorted(Comparator.comparing(AdminDepartmentListItem::getDepartmentName))
                .toList();

        return AdminDepartmentListResponse.builder()
                .globalScope(true)
                .selectedHospitalId(null)
                .selectedHospitalName("All hospitals")
                .totalDepartments(allDepartments.size())
                .departments(items)
                .build();
    }

    private AdminDepartmentListResponse buildSingleHospitalDepartmentList(UUID hospitalId) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

        List<Department> departments = departmentRepository.findByHospitalId(hospitalId);
        Map<UUID, Hospital> hospitalMap = Map.of(hospitalId, hospital);

        List<AdminDepartmentListItem> items = departments.stream()
                .map(dept -> mapDepartmentToListItem(dept, hospitalMap))
                .sorted(Comparator.comparing(AdminDepartmentListItem::getDepartmentName))
                .toList();

        return AdminDepartmentListResponse.builder()
                .globalScope(false)
                .selectedHospitalId(hospitalId)
                .selectedHospitalName(safeName(hospital.getName()))
                .totalDepartments(departments.size())
                .departments(items)
                .build();
    }

    private AdminDepartmentListItem mapDepartmentToListItem(Department dept, Map<UUID, Hospital> hospitalMap) {
        String hospitalName = "Hospital";
        if (dept.getHospital() != null && dept.getHospital().getId() != null) {
            Hospital hospital = hospitalMap.get(dept.getHospital().getId());
            if (hospital != null) {
                hospitalName = safeName(hospital.getName());
            }
        }

        int staffCount = (int) staffRepository.countByDepartmentId(dept.getId());
        int patientCount = 0;

        String loadStatus = determineLoadStatus(staffCount);

        return AdminDepartmentListItem.builder()
                .departmentId(dept.getId())
                .departmentName(dept.getName())
                .hospitalName(hospitalName)
                .hospitalId(dept.getHospital() != null ? dept.getHospital().getId() : null)
                .staffCount(staffCount)
                .patientCount(patientCount)
                .loadStatus(loadStatus)
                .build();
    }

    private String determineLoadStatus(int staffCount) {
        if (staffCount <= 0) {
            return "Inactive";
        } else if (staffCount > 15) {
            return "High Load";
        } else if (staffCount > 10) {
            return "Active";
        }
        return "Active";
    }
}
