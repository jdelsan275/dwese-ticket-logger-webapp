package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers;

import jakarta.servlet.http.HttpSession;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.User;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.UserIdentity;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.OAuth2ProviderCatalog;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.OAuth2AccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Controlador para manejar la gestión de cuentas de usuario y la vinculación/desvinculación de cuentas externas (OAuth2).
 * Proporciona métodos para mostrar las cuentas vinculadas, iniciar el proceso de vinculación con un proveedor OAuth2,
 * desvincular cuentas externas y establecer contraseñas locales.
 * Gestiona la sesión del usuario y proporciona mensajes de éxito o error según las acciones realizadas.
 */
@Controller
public class AccountController {
    public static final String LINKING_USER_ID = "LINKING_USER_ID";
    public static final String LINKING_USERNAME = "LINKING_USERNAME";

    private final UserRepository userRepository;
    private final OAuth2AccountService accountService;
    private final OAuth2ProviderCatalog providerCatalog;

    public AccountController(UserRepository userRepository, OAuth2AccountService accountService,
                             OAuth2ProviderCatalog providerCatalog) {
        this.userRepository = userRepository;
        this.accountService = accountService;
        this.providerCatalog = providerCatalog;
    }

    /**
     * Muestra la página de gestión de cuentas del usuario autenticado.
     * Obtiene las identidades vinculadas al usuario y los proveedores disponibles para vinculación.
     * También muestra mensajes de éxito o error almacenados en la sesión.
     *
     * @param auth    La autenticación del usuario actual.
     * @param session La sesión HTTP actual.
     * @param model   El modelo para pasar atributos a la vista.
     * @return La vista de gestión de cuentas.
     */
    @GetMapping("/accounts")
    public String accounts(Authentication auth, HttpSession session, Model model) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        List<UserIdentity> identities = accountService.getUserIdentities(user.getId());
        Set<String> linkedProviders = identities.stream().map(UserIdentity::getProvider).collect(Collectors.toSet());

        model.addAttribute("user", user);
        model.addAttribute("identities", identities);
        model.addAttribute("linkedProviders", linkedProviders);
        model.addAttribute("providers", providerCatalog.getProviders());

        model.addAttribute("message", session.getAttribute("accountMessage"));
        model.addAttribute("error", session.getAttribute("accountError"));
        session.removeAttribute("accountMessage");
        session.removeAttribute("accountError");

        return "accounts";
    }

    /**
     * Inicia el proceso de vinculación de una cuenta externa (OAuth2) con la cuenta del usuario autenticado.
     *
     * @param provider El proveedor OAuth2 con el que se desea vincular la cuenta.
     * @param auth     La autenticación del usuario actual.
     * @param session  La sesión HTTP actual.
     * @return Redirección a la página de autorización del proveedor OAuth2.
     */
    @GetMapping("/accounts/link/{provider}")
    public String startLinking(@PathVariable String provider, Authentication auth, HttpSession session) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        session.setAttribute(LINKING_USER_ID, user.getId());
        session.setAttribute(LINKING_USERNAME, user.getUsername());
        return "redirect:/oauth2/authorization/" + provider;
    }

    /**
     * Desvincula una cuenta externa (OAuth2) del usuario autenticado.
     * Actualiza la sesión del usuario para reflejar los cambios en las identidades vinculadas y el avatar.
     *
     * @param identityId El ID de la identidad a desvincular.
     * @param auth       La autenticación del usuario actual.
     * @param session    La sesión HTTP actual.
     * @return Redirección a la página de gestión de cuentas.
     */
    @PostMapping("/accounts/unlink/{identityId}")
    public String unlink(@PathVariable Long identityId, Authentication auth, HttpSession session) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        try {
            accountService.unlink(user.getId(), identityId);
            List<UserIdentity> remaining = accountService.getUserIdentities(user.getId());
            if (remaining.isEmpty()) {
                session.removeAttribute("userAvatar");
            } else {
                String nextAvatar = remaining.stream()
                        .map(UserIdentity::getAvatarUrl)
                        .filter(url -> url != null && !url.isBlank())
                        .findFirst()
                        .orElse(null);
                if (nextAvatar != null) {
                    session.setAttribute("userAvatar", nextAvatar);
                } else {
                    session.removeAttribute("userAvatar");
                }
            }
            session.setAttribute("accountMessage", "Cuenta desvinculada correctamente.");
        } catch (Exception e) {
            session.setAttribute("accountError", e.getMessage());
        }
        return "redirect:/accounts";
    }

    /**
     * Establece una contraseña local para el usuario autenticado.
     *
     * @param password          La nueva contraseña.
     * @param confirmPassword La confirmación de la nueva contraseña.
     * @param auth              La autenticación del usuario actual.
     * @param session           La sesión HTTP actual.
     * @return Redirección a la página de gestión de cuentas.
     */
    @PostMapping("/accounts/password")
    public String setPassword(@RequestParam String password,
                              @RequestParam String confirmPassword,
                              Authentication auth, HttpSession session) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        try {
            accountService.setLocalPassword(user.getId(), password, confirmPassword);
            session.setAttribute("accountMessage", "Contraseña local establecida. Ya puedes entrar con usuario y contraseña o desvincular proveedores.");
        } catch (Exception e) {
            session.setAttribute("accountError", e.getMessage());
        }
        return "redirect:/accounts";
    }
}
