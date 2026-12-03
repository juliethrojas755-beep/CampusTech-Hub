package com.campustech.hub.service;

import com.campustech.hub.dto.PageResponse;
import com.campustech.hub.dto.WorkshopMapper;
import com.campustech.hub.dto.WorkshopRequest;
import com.campustech.hub.dto.WorkshopResponse;
import com.campustech.hub.dto.WorkshopStatusRequest;
import com.campustech.hub.exception.BadRequestException;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.WorkshopRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class WorkshopService {
    private static final int TAMANO_MAXIMO = 50;
    // Lista cerrada: ordenar por cualquier propiedad que mande el cliente expondría campos internos
    // y un nombre inexistente haría fallar la consulta con un 500
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("dateTime", "title", "category");

    private final WorkshopRepository workshopRepository;

    public WorkshopService(WorkshopRepository workshopRepository) {
        this.workshopRepository = workshopRepository;
    }

    @Transactional
    public WorkshopResponse crear(WorkshopRequest request) {
        Workshop taller = WorkshopMapper.toEntity(request);
        return WorkshopMapper.toResponse(workshopRepository.save(taller));
    }

    public PageResponse<WorkshopResponse> listar(WorkshopStatus status, String category, String search,
                                                 int page, int size, String sort) {
        if (page < 0) {
            throw new BadRequestException("El número de página no puede ser negativo");
        }
        if (size < 1 || size > TAMANO_MAXIMO) {
            throw new BadRequestException("El tamaño de página debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        PageRequest pagina = PageRequest.of(page, size, construirOrden(sort));

        return PageResponse.de(workshopRepository
                .buscar(status, normalizarCategoria(category), patronDeBusqueda(search), pagina)
                .map(WorkshopMapper::toResponse));
    }

    // Formato "campo,direccion" (por ejemplo "title,desc"); sin dirección se usa asc. El id desempata al final
    // para que dos talleres con el mismo valor no cambien de página entre una consulta y otra
    private Sort construirOrden(String sort) {
        String[] partes = sort == null || sort.isBlank() ? new String[]{"dateTime"} : sort.strip().split(",", -1);
        String campo = partes[0].strip();
        String direccion = partes.length > 1 ? partes[1].strip().toLowerCase(Locale.ROOT) : "asc";

        if (partes.length > 2 || !CAMPOS_ORDENABLES.contains(campo)
                || !(direccion.equals("asc") || direccion.equals("desc"))) {
            throw new BadRequestException(
                    "Orden inválido: usa dateTime, title o category, seguido de asc o desc (por ejemplo dateTime,asc)");
        }
        return Sort.by(Sort.Direction.fromString(direccion), campo).and(Sort.by("id"));
    }

    // Una categoría vacía o con solo espacios se trata como "sin filtro" para no devolver una lista vacía por error
    private String normalizarCategoria(String category) {
        return category == null || category.isBlank() ? null : category.strip().toLowerCase(Locale.ROOT);
    }

    // Se escapan % y _ para que el texto del usuario se busque literal y no actúe como comodín de LIKE.
    // El carácter de escape es '!' porque MySQL ya usa la barra invertida como escape dentro de los textos SQL
    private String patronDeBusqueda(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String literal = search.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + literal + "%";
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
