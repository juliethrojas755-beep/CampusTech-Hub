package com.campustech.hub.service;

import com.campustech.hub.dto.WorkshopMapper;
import com.campustech.hub.dto.WorkshopRequest;
import com.campustech.hub.dto.WorkshopResponse;
import com.campustech.hub.dto.WorkshopStatusRequest;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.WorkshopRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class WorkshopService {
    // Primero los talleres más próximos; el id desempata para que el orden sea estable entre consultas
    private static final Sort ORDEN_POR_FECHA = Sort.by("dateTime").ascending().and(Sort.by("id"));

    private final WorkshopRepository workshopRepository;

    public WorkshopService(WorkshopRepository workshopRepository) {
        this.workshopRepository = workshopRepository;
    }

    @Transactional
    public WorkshopResponse crear(WorkshopRequest request) {
        Workshop taller = WorkshopMapper.toEntity(request);
        return WorkshopMapper.toResponse(workshopRepository.save(taller));
    }

    public List<WorkshopResponse> listar(WorkshopStatus status, String category) {
        // Una categoría vacía o con solo espacios se trata como "sin filtro" para no devolver una lista vacía por error
        String categoria = category == null || category.isBlank() ? null : category.strip();

        List<Workshop> talleres;
        if (status != null && categoria != null) {
            talleres = workshopRepository.findByStatusAndCategoryIgnoreCase(status, categoria, ORDEN_POR_FECHA);
        } else if (status != null) {
            talleres = workshopRepository.findByStatus(status, ORDEN_POR_FECHA);
        } else if (categoria != null) {
            talleres = workshopRepository.findByCategoryIgnoreCase(categoria, ORDEN_POR_FECHA);
        } else {
            talleres = workshopRepository.findAll(ORDEN_POR_FECHA);
        }

        return talleres.stream()
                .map(WorkshopMapper::toResponse)
                .toList();
    }

    public WorkshopResponse obtenerPorId(Long id) {
        return WorkshopMapper.toResponse(buscarPorId(id));
    }

    // Sin save(): la entidad está gestionada dentro de la transacción y Hibernate guarda los cambios al confirmar
    @Transactional
    public WorkshopResponse actualizar(Long id, WorkshopRequest request) {
        Workshop taller = buscarParaModificar(id);
        WorkshopStatus estado = taller.getStatus();

        if (estado == WorkshopStatus.FINALIZADO || estado == WorkshopStatus.CANCELADO) {
            throw new BusinessRuleException("No se puede editar un taller " + estado);
        }
        // La entidad también lo impide, pero con IllegalArgumentException (500); aquí se valida antes para responder 409
        if (request.maxCapacity() < taller.getOccupiedSlots()) {
            throw new BusinessRuleException("La capacidad máxima no puede ser menor que los "
                    + taller.getOccupiedSlots() + " cupos ocupados");
        }

        taller.actualizarDatos(
                request.title().strip(),
                request.description().strip(),
                request.mentorName().strip(),
                request.category().strip(),
                request.dateTime(),
                request.maxCapacity());
        return WorkshopMapper.toResponse(taller);
    }

    @Transactional
    public WorkshopResponse cambiarEstado(Long id, WorkshopStatusRequest request) {
        Workshop taller = buscarParaModificar(id);
        WorkshopStatus actual = taller.getStatus();
        WorkshopStatus destino = request.status();

        if (!actual.canTransitionTo(destino)) {
            throw new BusinessRuleException("No se puede cambiar un taller de " + actual + " a " + destino);
        }

        taller.cambiarEstado(destino);
        return WorkshopMapper.toResponse(taller);
    }

    // Bloquea la fila hasta el fin de la transacción: una edición y una inscripción al mismo taller se ejecutan
    // en orden, así nadie valida los cupos o el estado con datos que otra transacción está cambiando
    private Workshop buscarParaModificar(Long id) {
        return workshopRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un taller con ID " + id));
    }

    private Workshop buscarPorId(Long id) {
        return workshopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un taller con ID " + id));
    }
}
