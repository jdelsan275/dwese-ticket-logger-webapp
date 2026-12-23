package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio para gestionar las operaciones de persistencia relacionadas con la entidad UserIdentity.
 * Proporciona métodos para buscar identidades de usuario por proveedor y ID del proveedor, así como para obtener todas las identidades vinculadas a un usuario específico.
 * También permite verificar la existencia de identidades y contar el número de identidades asociadas a un usuario.
 */
public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {
    Optional<UserIdentity> findByProviderAndProviderUserId(String provider, String providerUserId);
    List<UserIdentity> findByUserIdOrderByProviderAsc(Long userId);
    boolean existsByUserIdAndProvider(Long userId, String provider);
    long countByUserId(Long userId);
}
