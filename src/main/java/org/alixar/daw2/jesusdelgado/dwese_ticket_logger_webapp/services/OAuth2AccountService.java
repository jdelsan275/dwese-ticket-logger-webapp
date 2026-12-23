package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services;

import lombok.extern.slf4j.Slf4j;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.User;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.UserIdentity;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2.OAuth2UserInfo;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserIdentityRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.UserRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Servicio para gestionar la vinculación y desvinculación de cuentas externas (OAuth2) con usuarios locales.
 * Proporciona métodos para resolver usuarios existentes, vincular nuevas cuentas externas, desvincular cuentas y establecer contraseñas locales.
 * También permite obtener las identidades vinculadas a un usuario.
 */
@Slf4j
@Service
public class OAuth2AccountService {
    private final UserIdentityRepository identityRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public OAuth2AccountService(UserIdentityRepository identityRepository, UserRepository userRepository, @Lazy PasswordEncoder passwordEncoder) {
        this.identityRepository = identityRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Resuelve un usuario existente basado en la información del proveedor OAuth2 y el correo electrónico verificado.
     * Si se encuentra una identidad existente, se actualiza la información del usuario y se devuelve el usuario correspondiente.
     * Si no se encuentra una identidad, pero el correo electrónico está verificado, se busca un usuario por correo electrónico y se vincula la nueva identidad.
     * Si no se encuentra ningún usuario, devuelve un Optional vacío.
     *
     * @param info          Información del proveedor OAuth2.
     * @param resolvedEmail Correo electrónico resuelto (puede ser null).
     * @return Optional que contiene el usuario resuelto o vacío si no se encuentra.
     */
    @Transactional
    public Optional<User> resolveUser(OAuth2UserInfo info, String resolvedEmail) {
        String email = (resolvedEmail != null && !resolvedEmail.isBlank())
                ? resolvedEmail.trim().toLowerCase()
                : (info.getEmail() != null && !info.getEmail().isBlank() ? info.getEmail().trim().toLowerCase() : null);

        Optional<UserIdentity> existing = identityRepository
                .findByProviderAndProviderUserId(info.getProvider(), info.getId());

        if (existing.isPresent()) {
            UserIdentity identity = existing.get();
            identity.setProviderUsername(info.getUsername());
            identity.setEmail(email);
            identity.setAvatarUrl(info.getAvatarUrl());
            identity.setLastLoginAt(LocalDateTime.now());
            identityRepository.save(identity);
            return userRepository.findById(identity.getUser().getId());
        }

        if (info.isEmailVerified() && email != null) {
            Optional<User> userByEmail = userRepository.findByEmail(email);
            if (userByEmail.isPresent()) {
                User user = userByEmail.get();
                log.info("Vinculando cuenta externa {} a usuario existente con email verificado: {}", info.getProvider(), email);
                createIdentity(user, info, email);
                return Optional.of(user);
            }
        }

        return Optional.empty();
    }

    /**
     * Vincula una cuenta externa a un usuario existente.
     * Verifica si la identidad ya está vinculada a otro usuario y lanza una excepción si es así.
     * También verifica si el usuario ya tiene una identidad vinculada para el mismo proveedor y lanza una excepción si es así.
     *
     * @param userId        ID del usuario local al que se vinculará la cuenta externa.
     * @param info          Información del proveedor OAuth2.
     * @param resolvedEmail Correo electrónico resuelto (puede ser null).
     */
    @Transactional
    public void link(Long userId, OAuth2UserInfo info, String resolvedEmail) {
        String email = (resolvedEmail != null && !resolvedEmail.isBlank())
                ? resolvedEmail.trim().toLowerCase()
                : (info.getEmail() != null && !info.getEmail().isBlank() ? info.getEmail().trim().toLowerCase() : null);
        Optional<UserIdentity> existing = identityRepository
                .findByProviderAndProviderUserId(info.getProvider(), info.getId());

        if (existing.isPresent()) {
            if (!existing.get().getUser().getId().equals(userId)) {
                throw new IllegalStateException("Esta cuenta externa ya está vinculada a otro usuario.");
            }
            return;
        }

        if (identityRepository.existsByUserIdAndProvider(userId, info.getProvider())) {
            throw new IllegalStateException("Ya tienes una cuenta de " + info.getProvider() + " vinculada.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        createIdentity(user, info, email);
    }
    /**
     * Desvincula una cuenta externa de un usuario existente.
     * Verifica si la identidad pertenece al usuario y lanza una excepción si no es así.
     * Si el usuario no tiene contraseña y es la única identidad, lanza una excepción.
     *
     * @param userId        ID del usuario local del que se desvinculará la cuenta externa.
     * @param identityId    ID de la identidad a desvincular.
     */
    @Transactional
    public void unlink(Long userId, Long identityId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        UserIdentity identity = identityRepository.findById(identityId)
                .filter(i -> i.getUser().getId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Identidad no encontrada"));

        long totalIdentities = identityRepository.countByUserId(userId);
        if (!user.hasPassword() && totalIdentities <= 1) {
            throw new IllegalStateException("No puedes desvincular tu único método de acceso sin tener contraseña.");
        }

        identityRepository.delete(identity);
    }

    /**
     * Establece una contraseña local para un usuario existente.
     * Verifica que la contraseña tenga al menos 8 caracteres y que coincida con la confirmación.
     * Si los parámetros no son válidos, lanza una excepción.
     *
     * @param userId              ID del usuario local al que se le establecerá la contraseña.
     * @param rawPassword         Contraseña sin codificar.
     * @param confirmPassword     Confirmación de la contraseña.
     */
    @Transactional
    public void setLocalPassword(Long userId, String rawPassword, String confirmPassword) {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (!rawPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Las contraseñas no coinciden.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        user.setPassword(passwordEncoder.encode(rawPassword));
        userRepository.save(user);
    }

    /**
     * Obtiene las identidades vinculadas a un usuario existente.
     *
     * @param userId ID del usuario del que se obtendrán las identidades.
     * @return Lista de identidades vinculadas al usuario.
     */
    public List<UserIdentity> getUserIdentities(Long userId) {
        return identityRepository.findByUserIdOrderByProviderAsc(userId);
    }

    /**
     * Crea una nueva identidad vinculada a un usuario existente.
     *
     * @param user  Usuario local al que se vinculará la identidad.
     * @param info  Información del proveedor OAuth2.
     * @param email Correo electrónico resuelto (puede ser null).
     */
    private void createIdentity(User user, OAuth2UserInfo info, String email) {
        UserIdentity identity = UserIdentity.builder()
                .user(user)
                .provider(info.getProvider())
                .providerUserId(info.getId())
                .providerUsername(info.getUsername())
                .email(email)
                .avatarUrl(info.getAvatarUrl())
                .linkedAt(LocalDateTime.now())
                .lastLoginAt(LocalDateTime.now())
                .build();
        identityRepository.save(identity);
    }
}
