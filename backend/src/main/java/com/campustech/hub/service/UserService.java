package com.campustech.hub.service;

import com.campustech.hub.dto.ChangePasswordRequest;
import com.campustech.hub.dto.UserRequest;
import com.campustech.hub.dto.UserResponse;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Role;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse crear(UserRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Ya existe un usuario con el correo " + email);
        }

        User usuario = new User(
                request.name().strip(),
                email,
                passwordEncoder.encode(request.password()),
                request.role());

        try {
            // saveAndFlush envía el INSERT ya, para que la restricción única se revise dentro de este método
            return toResponse(userRepository.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException excepcion) {
            // Otra petición registró el mismo correo entre la consulta existsByEmail y el INSERT
            throw new BusinessRuleException("Ya existe un usuario con el correo " + email);
        }
    }

    public List<UserResponse> listar(Role role) {
        Sort orden = Sort.by("id");
        List<User> usuarios = role == null
                ? userRepository.findAll(orden)
                : userRepository.findByRole(role, orden);

        return usuarios.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse cambiarEstadoActivo(Long id, boolean active, String emailAdministrador) {
        User usuario = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un usuario con ID " + id));

        // Evita que el único administrador se bloquee a sí mismo
        if (!active && usuario.getEmail().equals(emailAdministrador)) {
            throw new BusinessRuleException("No puedes desactivar tu propia cuenta");
        }

        if (active) {
            usuario.activar();
        } else {
            usuario.desactivar();
        }
        return toResponse(usuario);
    }

    public UserResponse obtenerPerfil(String email) {
        return toResponse(buscarPorEmail(email));
    }

    @Transactional
    public void cambiarPassword(String email, ChangePasswordRequest request) {
        User usuario = buscarPorEmail(email);

        if (!passwordEncoder.matches(request.currentPassword(), usuario.getPassword())) {
            throw new BusinessRuleException("La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(request.newPassword(), usuario.getPassword())) {
            throw new BusinessRuleException("La nueva contraseña debe ser diferente a la actual");
        }

        usuario.cambiarPassword(passwordEncoder.encode(request.newPassword()));
    }

    private User buscarPorEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un usuario con el correo " + email));
    }

    private UserResponse toResponse(User usuario) {
        return new UserResponse(
                usuario.getId(),
                usuario.getName(),
                usuario.getEmail(),
                usuario.getRole(),
                usuario.isActive(),
                usuario.getCreatedAt());
    }
}
