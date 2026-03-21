package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.HospitalAffiliation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HospitalAffiliationRepository extends JpaRepository<HospitalAffiliation, Long> {
    List<HospitalAffiliation> findByHospitalId(Long hospitalId);
    List<HospitalAffiliation> findByDoctorId(Long doctorId);
}
