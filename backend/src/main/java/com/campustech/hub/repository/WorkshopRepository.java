
package com.campustech.hub.repository;

import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    // Cada filtro es opcional: si llega null, su condición se cumple siempre. El service entrega category en
    // minúsculas y search ya convertido en patrón LIKE escapado, por eso aquí solo se compara
    @Query("""
            SELECT w FROM Workshop w
            WHERE (:status IS NULL OR w.status = :status)
              AND (:category IS NULL OR LOWER(w.category) = :category)
              AND (:search IS NULL
                   OR LOWER(w.title) LIKE :search ESCAPE '!'
                   OR LOWER(w.mentorName) LIKE :search ESCAPE '!')
            """)
    Page<Workshop> buscar(@Param("status") WorkshopStatus status,
                          @Param("category") String category,
                          @Param("search") String search,
                          Pageable pageable);

    // Bloquea el taller durante la transacción para proteger los cupos.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Workshop w WHERE w.id = :id")
    Optional<Workshop> findByIdForUpdate(@Param("id") Long id);
}
