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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private static final String TIPO_TOKEN = "Bearer";
    private static final String MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager,
                       UserRepository userRepository,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse iniciarSesion(LoginRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (DisabledException excepcion) {
            // Spring revisa "habilitado" ANTES de la clave, así que aquí aún no se sabe si la clave es correcta
            throw new BadCredentialsException(mensajeParaCuentaDesactivada(email, request.password()));
        } catch (AuthenticationException excepcion) {
            // Mismo mensaje si el correo no existe o la clave falla: no revela cuál de los dos fue
            throw new BadCredentialsException(MENSAJE_CREDENCIALES);
        }

        User usuario = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException(MENSAJE_CREDENCIALES));

        String token = jwtService.generarToken(usuario.getEmail(), usuario.getRole());
        return new LoginResponse(token, TIPO_TOKEN, usuario.getEmail(), usuario.getName(), usuario.getRole());
    }

    // Solo avisa que la cuenta está desactivada si quien consulta conoce la contraseña.
    // Así nadie puede descubrir qué correos están desactivados probando claves al azar.
    private String mensajeParaCuentaDesactivada(String email, String password) {
        boolean claveCorrecta = userRepository.findByEmail(email)
                .map(usuario -> passwordEncoder.matches(password, usuario.getPassword()))
                .orElse(false);

        return claveCorrecta
                ? "La cuenta está desactivada. Contacta al administrador"
                : MENSAJE_CREDENCIALES;
    }
}
