package com.campustech.hub.service;

import com.campustech.hub.dto.UserRequest;
import com.campustech.hub.dto.UserResponse;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        String email = request.email().strip().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Ya existe un usuario con el correo " + email);
        }

        User usuario = new User(
                request.name().strip(),
                email,
                passwordEncoder.encode(request.password()),
                request.role());

        return toResponse(userRepository.save(usuario));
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
