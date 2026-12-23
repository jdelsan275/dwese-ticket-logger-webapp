package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Role;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.User;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.UserIdentity;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.PendingOAuth2Registration;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.RoleRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserIdentityRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Servicio para manejar el registro de usuarios a través de proveedores OAuth2.
 * Proporciona métodos para sugerir nombres de usuario únicos y registrar nuevos usuarios vinculados a cuentas externas.
 * Gestiona la creación de usuarios locales, asignación de roles y almacenamiento de identidades de usuario vinculadas.
 */
@Service
public class UserRegistrationService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserIdentityRepository identityRepository;

    public UserRegistrationService(UserRepository userRepository, RoleRepository roleRepository,
                                   UserIdentityRepository identityRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.identityRepository = identityRepository;
    }

    /**
     * Sugiere un nombre de usuario único basado en la información del registro pendiente de OAuth2.
     * Prioriza el nombre real, el nombre de usuario del proveedor o el correo electrónico para generar una base para el nombre de usuario.
     * Normaliza el nombre, elimina caracteres especiales y verifica la disponibilidad del nombre de usuario en la base de datos.
     *
     * @param pending La información del registro pendiente de OAuth2.
     * @return Un nombre de usuario sugerido y único.
     */
    public String suggestUsername(PendingOAuth2Registration pending) {
        // Priorizar nombre real o username del proveedor antes que el email
        String base = pending.name();
        if (base == null || base.isBlank() || base.contains("@")) {
            base = pending.providerUsername();
        }
        if (base == null || base.isBlank()) {
            base = pending.email();
        }
        if (base != null && base.contains("@")) {
            base = base.substring(0, base.indexOf('@'));
        }
        if (base == null || base.isBlank()) {
            base = "usuario";
        }

        // Quitar tildes/diacríticos y pasar espacios a puntos
        base = Normalizer.normalize(base, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .replaceAll("\\s+", ".")
                .replaceAll("[^a-zA-Z0-9._-]", "")
                .toLowerCase();

        if (base.isBlank()) base = "usuario";

        String candidate = base;
        int counter = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + counter++;
        }
        return candidate;
    }

    /**
     * Registra un nuevo usuario basado en la información de registro pendiente de OAuth2.
     * Verifica la disponibilidad del nombre de usuario y el correo electrónico, y crea un nuevo usuario con los datos proporcionados.
     *
     * @param username El nombre de usuario sugerido.
     * @param email El correo electrónico del usuario.
     * @param pending La información del registro pendiente de OAuth2.
     * @return El usuario registrado.
     */
    @Transactional
    public User registerOAuth2User(String username, String email, PendingOAuth2Registration pending) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("El nombre de usuario ya está en uso.");
        }
        String finalEmail = pending.emailVerified() ? pending.email() : email;
        if (finalEmail != null && !finalEmail.isBlank() && userRepository.findByEmail(finalEmail).isPresent()) {
            throw new IllegalArgumentException("El email ya está registrado.");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Rol ROLE_USER no encontrado"));

        // Separar nombre y apellido si el proveedor devuelve nombre completo
        String rawName = (pending.name() != null && !pending.name().isBlank())
                ? pending.name().trim()
                : username;

        String firstName = rawName;
        String lastName = "";
        int spaceIdx = rawName.indexOf(' ');
        if (spaceIdx > 0) {
            firstName = rawName.substring(0, spaceIdx);
            lastName = rawName.substring(spaceIdx + 1).trim();
        }

        // Recortar a 50 caracteres por si el nombre del proveedor es muy largo
        if (firstName.length() > 50) firstName = firstName.substring(0, 50);
        if (lastName.length() > 50) lastName = lastName.substring(0, 50);

        User user = new User();
        user.setUsername(username);
        user.setEmail(finalEmail != null && finalEmail.isBlank() ? null : finalEmail);
        user.setPassword(null);
        user.setEnabled(true);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setImage(pending.avatarUrl()); // Guarda la foto de perfil de Facebook/Twitch
        user.setRoles(Set.of(userRole));
        user = userRepository.save(user);

        UserIdentity identity = UserIdentity.builder()
                .user(user)
                .provider(pending.provider())
                .providerUserId(pending.providerUserId())
                .providerUsername(pending.providerUsername())
                .email(pending.email())
                .avatarUrl(pending.avatarUrl())
                .linkedAt(LocalDateTime.now())
                .lastLoginAt(LocalDateTime.now())
                .build();
        identityRepository.save(identity);

        return user;
    }
}