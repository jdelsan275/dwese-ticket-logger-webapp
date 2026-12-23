package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.dto.OAuth2RegisterForm;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.User;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.PendingOAuth2Registration;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.SignInService;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.UserRegistrationService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Controlador para manejar el registro de usuarios a través de OAuth2.
 * Proporciona métodos para mostrar el formulario de registro y procesar el registro de un usuario OAuth2 pendiente.
 * Gestiona la sesión del usuario y realiza el inicio de sesión automático después del registro exitoso.
 */
@Controller
public class RegistrationController {
    public static final String PENDING_REGISTRATION = "PENDING_OAUTH2_REGISTRATION";

    private final UserRegistrationService registrationService;
    private final SignInService signInService;

    public RegistrationController(UserRegistrationService registrationService, SignInService signInService) {
        this.registrationService = registrationService;
        this.signInService = signInService;
    }

    /**
     * Muestra el formulario de registro para un usuario OAuth2 pendiente.
     * Si no hay un registro pendiente en la sesión, redirige al inicio de sesión.
     *
     * @param session La sesión HTTP actual.
     * @param model   El modelo para pasar atributos a la vista.
     * @return La vista del formulario de registro o redirección al inicio de sesión.
     */
    @GetMapping("/register/oauth2")
    public String showOAuth2Register(HttpSession session, Model model) {
        PendingOAuth2Registration pending = (PendingOAuth2Registration) session.getAttribute(PENDING_REGISTRATION);
        if (pending == null) {
            return "redirect:/login";
        }

        OAuth2RegisterForm form = new OAuth2RegisterForm();
        form.setUsername(registrationService.suggestUsername(pending));
        form.setEmail(pending.email());

        model.addAttribute("pending", pending);
        model.addAttribute("form", form);
        return "register-oauth2";
    }

    /**
     * Procesa el formulario de registro para un usuario OAuth2 pendiente.
     *
     * @param form      El formulario de registro con los datos del usuario.
     * @param result    El resultado de la validación del formulario.
     * @param session   La sesión HTTP actual.
     * @param model     El modelo para pasar atributos a la vista.
     * @param request   La solicitud HTTP.
     * @param response  La respuesta HTTP.
     * @return La vista del formulario de registro o redirección a la página principal.
     */
    @PostMapping("/register/oauth2")
    public String processOAuth2Register(@Valid @ModelAttribute("form") OAuth2RegisterForm form,
                                        BindingResult result, HttpSession session, Model model,
                                        HttpServletRequest request, HttpServletResponse response) {
        PendingOAuth2Registration pending = (PendingOAuth2Registration) session.getAttribute(PENDING_REGISTRATION);
        if (pending == null) {
            return "redirect:/login";
        }

        if (result.hasErrors()) {
            model.addAttribute("pending", pending);
            return "register-oauth2";
        }

        try {
            User user = registrationService.registerOAuth2User(form.getUsername(), form.getEmail(), pending);
            session.removeAttribute(PENDING_REGISTRATION);
            UserDetails userDetails = signInService.load(user.getUsername());
            signInService.signIn(userDetails, request, response);
            if (user.getImage() != null && !user.getImage().isBlank()) {
                request.getSession(true).setAttribute("userAvatar", user.getImage());
            }
            return "redirect:/";
        } catch (IllegalArgumentException e) {
            model.addAttribute("pending", pending);
            model.addAttribute("error", e.getMessage());
            return "register-oauth2";
        }
    }
}
