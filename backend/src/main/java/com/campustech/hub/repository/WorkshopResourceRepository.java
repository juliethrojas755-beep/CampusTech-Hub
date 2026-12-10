package com.campustech.hub.repository;

import com.campustech.hub.model.WorkshopResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkshopResourceRepository extends JpaRepository<WorkshopResource, Long> {

    List<WorkshopResource> findByWorkshopId(Long workshopId);
}
