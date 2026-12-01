package com.campustech.hub.service;

import com.campustech.hub.dto.LoginRequest;
import com.campustech.hub.dto.LoginResponse;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import com.campustech.hub.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final String TIPO_TOKEN = "Bearer";
    private static final String MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager,
                       UserRepository userRepository,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse iniciarSesion(LoginRequest request) {
        String email = request.email().strip().toLowerCase();

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (DisabledException excepcion) {
            throw new BadCredentialsException("La cuenta está desactivada. Contacta al administrador");
        } catch (AuthenticationException excepcion) {
            // Mismo mensaje si el correo no existe o la clave falla: no revela cuál de los dos fue
            throw new BadCredentialsException(MENSAJE_CREDENCIALES);
        }

        User usuario = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException(MENSAJE_CREDENCIALES));

        String token = jwtService.generarToken(usuario.getEmail(), usuario.getRole());
        return new LoginResponse(token, TIPO_TOKEN, usuario.getEmail(), usuario.getName(), usuario.getRole());
    }
}
