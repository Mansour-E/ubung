package de.medipolis.integration.repository;

import de.medipolis.integration.model.PatientOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientOrderRepository extends JpaRepository<PatientOrder, Long> {

    Optional<PatientOrder> findByCorrelationId(String correlationId);

    List<PatientOrder> findByStatus(PatientOrder.OrderStatus status);

    @Query("SELECT o FROM PatientOrder o WHERE o.sourceHospital = :hospital AND o.status = :status")
    List<PatientOrder> findByHospitalAndStatus(
            @Param("hospital") String hospital,
            @Param("status") PatientOrder.OrderStatus status
    );

    boolean existsByCorrelationId(String correlationId);
}
