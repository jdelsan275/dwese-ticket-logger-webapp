package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

/**
 * Servicio para manejar el inicio y cierre de sesión de usuarios en la aplicación.
 * Proporciona métodos para cargar detalles del usuario, iniciar sesión y cerrar sesión.
 * Utiliza UserDetailsService para obtener información del usuario y SecurityContextRepository para gestionar el contexto de seguridad en la sesión HTTP.
 */
@Service
public class SignInService {
    private final UserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public SignInService(UserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    // Carga los detalles del usuario a partir de su nombre de usuario.
    public UserDetails load(String username) {
        return userDetailsService.loadUserByUsername(username);
    }

    // Inicia sesión para el usuario especificado, estableciendo el contexto de seguridad en la sesión HTTP.
    public void signIn(UserDetails userDetails, HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    // Cierra la sesión del usuario actual, limpiando el contexto de seguridad y la sesión HTTP.
    public void signOut(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().getAuthentication());
    }
}
