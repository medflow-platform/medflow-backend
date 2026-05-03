package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByPatientId(String patientId);
    List<Claim> findByDoctorId(String doctorId);
    List<Claim> findByStatus(ClaimStatus status);

    Page<Claim> findAll(Pageable pageable);

    @Query("SELECT c FROM Claim c WHERE LOWER(c.insuranceCompany) LIKE LOWER(CONCAT('%', :company, '%'))")
    List<Claim> findByInsuranceCompanyContainingIgnoreCase(@Param("company") String company);

    boolean existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
            String patientId, String doctorId, BigDecimal amount, LocalDateTime createdAt);

    @Query("SELECT SUM(c.amount) FROM Claim c WHERE c.patientId = :patientId AND c.status IN ('APPROVED', 'PAID') AND YEAR(c.createdAt) = :year")
    Optional<BigDecimal> sumApprovedAmountByPatientIdAndYear(@Param("patientId") String patientId, @Param("year") int year);

    @Query("SELECT c FROM Claim c WHERE LOWER(c.insuranceCompany) = LOWER(:insuranceCompany) AND c.status IN :statuses")
    List<Claim> findByInsuranceCompanyAndStatusIn(@Param("insuranceCompany") String insuranceCompany, @Param("statuses") List<ClaimStatus> statuses);
}
