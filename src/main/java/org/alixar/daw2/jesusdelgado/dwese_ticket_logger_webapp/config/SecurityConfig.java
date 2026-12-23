package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.handlers.CustomOAuth2FailureHandler;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.handlers.CustomOAuth2SuccessHandler;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.CustomUserDetailsService;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.web.SecurityFilterChain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Configura la seguridad de la aplicación, definiendo autenticación y
 * autorización para diferentes roles de usuario, y gestionando la política de sesiones.
 */
@Slf4j
@Configuration
@EnableMethodSecurity()  // Activa la seguridad basada en métodos
@EnableWebSecurity
public class SecurityConfig {
    private final CustomUserDetailsService userDetailsService;
    private final CustomOAuth2SuccessHandler customOAuth2SuccessHandler;
    private final CustomOAuth2FailureHandler customOAuth2FailureHandler;
    private final UserRepository userRepository;
    private final ClientRegistrationRepository clientRegistrationRepository;

    public SecurityConfig(CustomUserDetailsService userDetailsService, CustomOAuth2SuccessHandler customOAuth2SuccessHandler,
                          CustomOAuth2FailureHandler customOAuth2FailureHandler, UserRepository userRepository, ClientRegistrationRepository clientRegistrationRepository) {
        this.userDetailsService = userDetailsService;
        this.customOAuth2SuccessHandler = customOAuth2SuccessHandler;
        this.customOAuth2FailureHandler = customOAuth2FailureHandler;
        this.userRepository = userRepository;
        this.clientRegistrationRepository = clientRegistrationRepository;
    }

    /**
     * Configura el filtro de seguridad para las solicitudes HTTP, especificando las
     * rutas permitidas y los roles necesarios para acceder a diferentes endpoints.
     * Configura la autenticación basada en formularios y OAuth2, así como la gestión de sesiones.
     *
     * @param http instancia de {@link HttpSecurity} para configurar la seguridad.
     * @return una instancia de {@link SecurityFilterChain} que contiene la configuración de seguridad.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        log.info("Entrando en el método securityFilterChain");
        // Configuración de seguridad
        http.authorizeHttpRequests(auth -> {
            log.debug("Configurando autorización de solicitudes HTTP");
            auth
                    .requestMatchers("/", "/login", "/register" , "/register/**", "/css/**", "/img/**", "/error").permitAll() // Acceso anónimo
                    .requestMatchers("/admin").hasRole("ADMIN") // Solo ADMIN
                    .requestMatchers("/*/new", "/*/edit", "/*/insert", "/*/delete", "/supermarkets", "/locations", "/categories").hasAnyRole("ADMIN", "MANAGER")
                    .requestMatchers("/tickets").hasRole("USER") // Solo USER
                    .requestMatchers("/regions", "/provinces").authenticated() // Cualquier usuario autenticado
                    .anyRequest().authenticated(); // Cualquier otra solicitud requiere autenticación
        })
                .formLogin(form -> {
                    log.debug("Configurando formulario de inicio de sesión");
                    form
                            .loginPage("/login") // Página personalizada de login
                            .defaultSuccessUrl("/") // Redirige al inicio después del login
                            // Configura un manejador de éxito para establecer el avatar del usuario en la sesión
                            .successHandler((request, response, authentication) -> {
                                userRepository.findByUsername(authentication.getName()).ifPresent(u -> {
                                    if (u.getImage() != null && !u.getImage().isBlank()) {
                                        request.getSession(true).setAttribute("userAvatar", u.getImage());
                                    } else {
                                        request.getSession(true).removeAttribute("userAvatar");
                                    }
                                });
                                response.sendRedirect("/");
                            })
                            .permitAll(); // Permite acceso a la página de login a todos los usuarios
                })
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login") // Página personalizada de login para OAuth2
                        .successHandler(customOAuth2SuccessHandler) // Maneja el éxito de la autenticación OAuth2
                        .failureHandler(customOAuth2FailureHandler) // Maneja el fallo de la autenticación OAuth2
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(
                                        twitchClaimsAuthorizationRequestResolver(clientRegistrationRepository)
                                )))
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout") // Redirige al login después del logout
                        .permitAll())
                .sessionManagement(session -> {
                    log.debug("Configurando política de gestión de sesiones");
                    session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED); // Usa sesiones cuando sea necesario
                });
        log.info("Saliendo del método securityFilterChain");
        return http.build();
    }

    /**
     * Configura el proveedor de autenticación para usar el servicio de detalles de usuario
     * personalizado y el codificador de contraseñas.
     *
     * @return una instancia de {@link DaoAuthenticationProvider} para la autenticación.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * Configura el codificador de contraseñas para cifrar las contraseñas de los usuarios
     * utilizando BCrypt.
     *
     * @return una instancia de {@link PasswordEncoder} que utiliza Bcrypt para cifrar contraseñas.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        log.info("Entrando en el método passwordEncoder");
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        log.info("Saliendo del método passwordEncoder");
        return encoder;
    }

    private OAuth2AuthorizationRequestResolver twitchClaimsAuthorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository) {
        DefaultOAuth2AuthorizationRequestResolver defaultResolver =
                new DefaultOAuth2AuthorizationRequestResolver(
                        clientRegistrationRepository, "/oauth2/authorization");

        return new OAuth2AuthorizationRequestResolver() {
            @Override
            public OAuth2AuthorizationRequest resolve(@NonNull HttpServletRequest request) {
                return customize(defaultResolver.resolve(request));
            }

            @Override
            public OAuth2AuthorizationRequest resolve(@NonNull HttpServletRequest request, @NonNull String clientRegistrationId) {
                return customize(defaultResolver.resolve(request, clientRegistrationId));
            }

            private OAuth2AuthorizationRequest customize(OAuth2AuthorizationRequest req) {
                if (req == null || !"twitch".equals(req.getAttributes().get(OAuth2ParameterNames.REGISTRATION_ID))) {
                    return req;
                }
                Map<String, Object> extraParams = new LinkedHashMap<>(req.getAdditionalParameters());
                extraParams.putIfAbsent(
                        "claims",
                        "{\"id_token\":{\"email\":null,\"email_verified\":null,\"preferred_username\":null},\"userinfo\":{\"email\":null,\"email_verified\":null,\"picture\":null,\"preferred_username\":null}}"
                );
                return OAuth2AuthorizationRequest.from(req)
                        .additionalParameters(extraParams)
                        .build();
            }
        };
    }
}
