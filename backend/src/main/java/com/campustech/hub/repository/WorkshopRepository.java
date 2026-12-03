
package com.campustech.hub.repository;

import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkshopRepository extends JpaRepository<Workshop, Long> {

    List<Workshop> findByStatus(WorkshopStatus status, Sort orden);

    List<Workshop> findByCategoryIgnoreCase(String category, Sort orden);

    List<Workshop> findByStatusAndCategoryIgnoreCase(
            WorkshopStatus status, String category, Sort orden);

    // Bloquea el taller durante la transacción para proteger los cupos.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Workshop w WHERE w.id = :id")
    Optional<Workshop> findByIdForUpdate(@Param("id") Long id);
}
