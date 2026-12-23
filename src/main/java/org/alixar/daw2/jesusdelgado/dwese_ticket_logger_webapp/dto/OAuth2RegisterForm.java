package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO (Data Transfer Object) para el formulario de registro de usuarios OAuth2.
 * Contiene campos para el nombre de usuario y el correo electrónico, junto con validaciones para garantizar que los datos ingresados sean correctos.
 * Se utiliza para capturar la información del usuario durante el proceso de registro después de la autenticación OAuth2.
 */
@Getter
@Setter
public class OAuth2RegisterForm {
    @NotBlank(message = "{msg.oauth2.username.notBlank}")
    @Size(min = 3, max = 30, message = "{msg.oauth2.username.size}")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "{msg.oauth2.username.pattern}")
    private String username;

    @Email(message = "{msg.oauth2.email.invalid}")
    private String email;
}
