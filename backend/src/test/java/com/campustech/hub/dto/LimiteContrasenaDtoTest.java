package com.campustech.hub.dto;

import com.campustech.hub.model.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BCrypt solo procesa los primeros 72 bytes de la contraseña. Estas pruebas demuestran
 * que los DTO rechazan (400) las contraseñas más largas antes de llegar al cifrado.
 */
class LimiteContrasenaDtoTest {

    private static final String CLAVE_DE_72 = "a".repeat(72);
    private static final String CLAVE_DE_73 = "a".repeat(73);

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarFabrica() {
        fabrica.close();
    }

    @Test
    void userRequest_aceptaContrasenaDe72Caracteres() {
        assertThat(validador.validate(new UserRequest("Ana", "ana@campustech.com", CLAVE_DE_72, Role.USER))).isEmpty();
    }

    @Test
    void userRequest_rechazaContrasenaDe73Caracteres() {
        Set<ConstraintViolation<UserRequest>> errores =
                validador.validate(new UserRequest("Ana", "ana@campustech.com", CLAVE_DE_73, Role.USER));

        assertThat(errores).extracting(ConstraintViolation::getMessage)
                .containsExactly("La contraseña debe tener entre 8 y 72 caracteres");
    }

    @Test
    void changePasswordRequest_aceptaContrasenasDe72Caracteres() {
        assertThat(validador.validate(new ChangePasswordRequest(CLAVE_DE_72, CLAVE_DE_72))).isEmpty();
    }

    @Test
    void changePasswordRequest_rechazaActualYNuevaDe73Caracteres() {
        Set<ConstraintViolation<ChangePasswordRequest>> errores =
                validador.validate(new ChangePasswordRequest(CLAVE_DE_73, CLAVE_DE_73));

        assertThat(errores).extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        "La contraseña actual no puede superar 72 caracteres",
                        "La nueva contraseña debe tener entre 8 y 72 caracteres");
    }

    @Test
    void loginRequest_rechazaContrasenaDe73Caracteres() {
        Set<ConstraintViolation<LoginRequest>> errores =
                validador.validate(new LoginRequest("ana@campustech.com", CLAVE_DE_73));

        assertThat(errores).extracting(ConstraintViolation::getMessage)
                .containsExactly("La contraseña no puede superar 72 caracteres");
    }
}
