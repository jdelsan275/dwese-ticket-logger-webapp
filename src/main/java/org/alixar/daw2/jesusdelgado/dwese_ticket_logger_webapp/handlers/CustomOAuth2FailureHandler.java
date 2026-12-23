package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.handlers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Manejador de fallo de autenticación OAuth2 personalizado que gestiona la lógica cuando ocurre un error durante el proceso de autenticación.
 * Se encarga de limpiar el contexto de seguridad, invalidar la sesión actual y redirigir al usuario a la página de inicio de sesión con un mensaje de error.
 * Este manejador se utiliza para proporcionar retroalimentación al usuario cuando no se puede completar el inicio de sesión externo.
 */
@Component
public class CustomOAuth2FailureHandler implements AuthenticationFailureHandler {
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, @NonNull HttpServletResponse response,
                                        @NonNull AuthenticationException exception) throws IOException {
        SecurityContextHolder.clearContext();
        if (request.getSession(false) != null) {
            request.getSession(false).invalidate();
        }
        request.getSession(true).setAttribute("loginError",
                "No se pudo completar el inicio de sesión externo: " + exception.getMessage());
        response.sendRedirect("/login");
    }
}
