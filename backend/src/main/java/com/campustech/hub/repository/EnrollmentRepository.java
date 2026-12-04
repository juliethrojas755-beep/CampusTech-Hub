
package com.campustech.hub.repository;

import com.campustech.hub.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.campustech.hub.model.WorkshopStatus;
import java.time.LocalDateTime;
import java.util.Optional;

import java.util.List;

public interface EnrollmentRepository
        extends JpaRepository<Enrollment, Long> {

    boolean existsByUserIdAndWorkshopId(
            Long userId, Long workshopId);

    Optional<Enrollment> findByUserIdAndWorkshopId(
            Long userId, Long workshopId);

    boolean existsByUserIdAndWorkshopStatusAndWorkshopDateTime(
            Long userId, WorkshopStatus status, LocalDateTime dateTime);

    long countByWorkshopId(Long workshopId);

    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(
            Long userId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.user
            WHERE e.workshop.id = :workshopId
            ORDER BY e.enrolledAt ASC
            """)
    List<Enrollment> findAttendeesByWorkshopId(
            @Param("workshopId") Long workshopId);
}
