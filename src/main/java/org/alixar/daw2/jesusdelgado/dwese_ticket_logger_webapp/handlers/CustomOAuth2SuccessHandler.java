package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.handlers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers.AccountController;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers.RegistrationController;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.User;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.OAuth2UserInfo;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.OAuth2UserInfoFactory;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.PendingOAuth2Registration;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.OAuth2AccountService;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.SignInService;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

/**
 * Manejador de éxito de autenticación OAuth2 personalizado que gestiona la lógica de inicio de sesión y vinculación de cuentas.
 * Se encarga de resolver usuarios existentes, crear nuevas cuentas y manejar la vinculación de cuentas externas con usuarios locales.
 * También gestiona la actualización de la información del usuario, como el avatar, y asegura que los usuarios deshabilitados no puedan iniciar sesión.
 */
@Component
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {
    private final OAuth2AccountService accountService;
    private final SignInService signInService;
    private final UserRepository userRepository;

    public CustomOAuth2SuccessHandler(OAuth2AccountService accountService, SignInService signInService,
                                      UserRepository userRepository) {
        this.accountService = accountService;
        this.signInService = signInService;
        this.userRepository = userRepository;
    }

    /**
     * Maneja el éxito de la autenticación OAuth2.
     * Dependiendo del estado del usuario y la información proporcionada por el proveedor OAuth2, realiza las siguientes acciones:
     * - Vincula una cuenta externa a un usuario existente si ya hay una sesión activa.
     * - Resuelve un usuario existente o crea una nueva cuenta si es necesario.
     * - Inicia sesión como el usuario local con sus roles y actualiza la información del avatar si es necesario.
     * @param request La solicitud HTTP entrante.
     * @param response La respuesta HTTP saliente.
     * @param authentication La autenticación que contiene la información del usuario autenticado.
     * @throws IOException Si ocurre un error de E/S durante la redirección.
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, @NonNull HttpServletResponse response,
                                        @NonNull Authentication authentication) throws IOException {
        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
        String provider = token.getAuthorizedClientRegistrationId();
        OAuth2UserInfo info = OAuth2UserInfoFactory.from(provider, token.getPrincipal());
        HttpSession session = request.getSession();
        String email = info.getEmail();

        // CASO A: El usuario ya tenía sesión y está vinculando otra cuenta
        Long linkingUserId = (Long) session.getAttribute(AccountController.LINKING_USER_ID);
        String linkingUsername = (String) session.getAttribute(AccountController.LINKING_USERNAME);
        if (linkingUserId != null) {
            session.removeAttribute(AccountController.LINKING_USER_ID);
            session.removeAttribute(AccountController.LINKING_USERNAME);
            try {
                accountService.link(linkingUserId, info, email);
                session.setAttribute("accountMessage", "Cuenta de " + provider + " vinculada correctamente.");
            } catch (Exception e) {
                session.setAttribute("accountError", e.getMessage());
            }
            UserDetails userDetails = signInService.load(linkingUsername);
            signInService.signIn(userDetails, request, response);
            response.sendRedirect("/accounts");
            return;
        }

        // Buscar cuenta existente o coincidencia por email verificado
        Optional<User> user = accountService.resolveUser(info, email);

        // CASO C: Cuenta nueva, completar registro
        if (user.isEmpty()) {
            signInService.signOut(request, response);
            HttpSession newSession = request.getSession(true);
            newSession.setAttribute(
                    RegistrationController.PENDING_REGISTRATION,
                    PendingOAuth2Registration.from(info)
            );
            response.sendRedirect("/register/oauth2");
            return;
        }

        if (!user.get().isEnabled()) {
            signInService.signOut(request, response);
            request.getSession(true).setAttribute("loginError", "Tu cuenta de usuario está deshabilitada.");
            response.sendRedirect("/login");
            return;
        }

        // CASO B: Iniciar sesión como el usuario local con sus roles y actualizar la información del avatar si es necesario
        UserDetails userDetails = signInService.load(user.get().getUsername());
        signInService.signIn(userDetails, request, response);

        String providerAvatar = info.getAvatarUrl();
        String avatar = (providerAvatar != null && !providerAvatar.isBlank())
                ? providerAvatar
                : user.get().getImage();

        if (providerAvatar != null && !providerAvatar.isBlank()) {
            user.get().setImage(providerAvatar);
            userRepository.save(user.get());
        }

        if (avatar != null && !avatar.isBlank()) {
            request.getSession(true).setAttribute("userAvatar", avatar);
        } else {
            request.getSession(true).removeAttribute("userAvatar");
        }

        response.sendRedirect("/");
    }
}
