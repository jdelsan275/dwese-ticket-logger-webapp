package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers;

import jakarta.servlet.http.HttpSession;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.OAuth2ProviderCatalog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador para manejar la página de inicio de sesión.
 * Proporciona un method para mostrar la página de inicio de sesión con los proveedores OAuth2 disponibles.
 * También maneja la visualización de mensajes de error de inicio de sesión almacenados en la sesión.
 */
@Controller
public class  LoginController {
    @Autowired
    private OAuth2ProviderCatalog providerCatalog;

    @GetMapping("/login")
    public String login(HttpSession session, Model model) {
        model.addAttribute("providers", providerCatalog.getProviders());
        Object loginError = session.getAttribute("loginError");
        if (loginError != null) {
            model.addAttribute("loginError", loginError);
            session.removeAttribute("loginError");
        }
        return "login"; // Redirige a una plantilla personalizada de login
    }
}
