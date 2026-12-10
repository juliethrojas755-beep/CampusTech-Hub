
package com.campustech.hub.service;

import com.campustech.hub.dto.EnrollmentMapper;
import com.campustech.hub.dto.EnrollmentResponse;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.DuplicateEnrollmentException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.exception.WorkshopFullException;
import com.campustech.hub.model.Enrollment;
import com.campustech.hub.model.User;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.EnrollmentRepository;
import com.campustech.hub.repository.UserRepository;
import com.campustech.hub.repository.WorkshopRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final WorkshopRepository workshopRepository;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            WorkshopRepository workshopRepository) {

        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.workshopRepository = workshopRepository;
    }

    // Registrar una inscripción y ocupar un cupo.
    @Transactional
    public EnrollmentResponse enroll(Long workshopId, String email) {

        User user = findUserForUpdate(email);
        Workshop workshop = findWorkshopForUpdate(workshopId);

        validateWorkshopStatus(workshop);

        if (enrollmentRepository.existsByUserIdAndWorkshopId(
                user.getId(), workshopId)) {
            throw new DuplicateEnrollmentException();
        }

        if (!workshop.tieneCuposDisponibles()) {
            throw new WorkshopFullException();
        }

        if (enrollmentRepository.existsByUserIdAndWorkshopStatusAndWorkshopDateTime(
                user.getId(), WorkshopStatus.PROGRAMADO, workshop.getDateTime())) {
            throw new BusinessRuleException("Ya tienes otro taller programado en ese horario");
        }

        workshop.ocuparCupo();

        Enrollment enrollment = new Enrollment(
                user,
                workshop,
                LocalDateTime.now()
        );

        Enrollment savedEnrollment =
                enrollmentRepository.save(enrollment);

        return EnrollmentMapper.toResponse(savedEnrollment);
    }

    // Cancelar una inscripción y liberar un cupo.
    @Transactional
    public void cancel(Long workshopId, String email) {

        User user = findUserForUpdate(email);
        Workshop workshop = findWorkshopForUpdate(workshopId);

        validateWorkshopStatus(workshop);

        Enrollment enrollment = enrollmentRepository
                .findByUserIdAndWorkshopId(
                        user.getId(), workshopId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No tienes una inscripción en este taller"));

        workshop.liberarCupo();

        enrollmentRepository.delete(enrollment);
    }

    // Consultar las inscripciones del usuario autenticado.
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> myEnrollments(String email) {

        User user = findUserByEmail(email);

        return enrollmentRepository
                .findByUserIdOrderByEnrolledAtDesc(user.getId())
                .stream()
                .map(EnrollmentMapper::toResponse)
                .toList();
    }

    // Consultar los asistentes de un taller.
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> attendeesByWorkshop(
            Long workshopId) {

        if (!workshopRepository.existsById(workshopId)) {
            throw new ResourceNotFoundException(
                    "Taller no encontrado");
        }

        return enrollmentRepository
                .findAttendeesByWorkshopId(workshopId)
                .stream()
                .map(EnrollmentMapper::toResponse)
                .toList();
    }

    // Buscar el taller aplicando bloqueo pesimista.
    private Workshop findWorkshopForUpdate(Long workshopId) {

        return workshopRepository.findByIdForUpdate(workshopId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Taller no encontrado"));
    }

    private User findUserForUpdate(String email) {
        return userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    // Buscar al usuario mediante su correo electrónico.
    private User findUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario no encontrado"));
    }

    // Solo se permiten operaciones en talleres programados.
    private void validateWorkshopStatus(Workshop workshop) {

        if (workshop.getStatus() != WorkshopStatus.PROGRAMADO) {
            throw new BusinessRuleException(
                    "El taller debe estar en estado PROGRAMADO");
        }
    }
    @Transactional
    public EnrollmentResponse updateAttendance(Long workshopId, Long userId, AttendanceRequest request)
    {
        Enrollment enrollment = enrollmentRepository.findByUserIdAndWorkshopId(userId, workshopId) .orElseThrow(() -> new ResourceNotFoundException( "No se encontró inscripción para el usuario " + userId + " en el taller " + workshopId ));
        WorkshopStatus status = enrollment.getWorkshop().getStatus();
        if (status != WorkshopStatus.EN_CURSO && status != WorkshopStatus.FINALIZADO) {
            throw new BusinessRuleException(
                    "Solo se puede registrar asistencia cuando el taller está EN_CURSO o FINALIZADO. Estado actual: " + status
            );
        }

        enrollment.setAttended(request.attended());
        Enrollment updated = enrollmentRepository.save(enrollment);
        return toResponse(updated);
    }
}
