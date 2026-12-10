package com.campustech.hub.service;

import com.campustech.hub.dto.ResourceRequest;
import com.campustech.hub.dto.ResourceResponse;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopResource;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.WorkshopRepository;
import com.campustech.hub.repository.WorkshopResourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WorkshopResourceService {

    private final WorkshopResourceRepository resourceRepository;
    private final WorkshopRepository workshopRepository;

    public WorkshopResourceService(WorkshopResourceRepository resourceRepository,
                                   WorkshopRepository workshopRepository) {
        this.resourceRepository = resourceRepository;
        this.workshopRepository = workshopRepository;
    }

    @Transactional
    public ResourceResponse addResource(Long workshopId, ResourceRequest request) {
        Workshop workshop = workshopRepository.findByIdForUpdate(workshopId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un taller con ID " + workshopId));
        if (workshop.getStatus() == WorkshopStatus.CANCELADO) {
            throw new BusinessRuleException("No se puede agregar material a un taller CANCELADO");
        }

        WorkshopResource resource = new WorkshopResource(request.title(), request.resourceUrl(), workshop);
        return toResponse(resourceRepository.save(resource));
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getResourcesByWorkshop(Long workshopId) {
        if (!workshopRepository.existsById(workshopId)) {
            throw new ResourceNotFoundException("No existe un taller con ID " + workshopId);
        }

        return resourceRepository.findByWorkshopId(workshopId).stream()
                .map(this::toResponse)
                .toList();
    }

    private ResourceResponse toResponse(WorkshopResource resource) {
        return new ResourceResponse(resource.getId(), resource.getTitle(), resource.getResourceUrl(),
                resource.getWorkshop().getId());
    }
}
