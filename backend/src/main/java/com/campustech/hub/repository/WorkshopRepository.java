package com.campustech.hub.repository;

import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkshopRepository extends JpaRepository<Workshop, Long> {
    List<Workshop> findByStatus(WorkshopStatus status, Sort orden);

    List<Workshop> findByCategoryIgnoreCase(String category, Sort orden);

    List<Workshop> findByStatusAndCategoryIgnoreCase(WorkshopStatus status, String category, Sort orden);
}
