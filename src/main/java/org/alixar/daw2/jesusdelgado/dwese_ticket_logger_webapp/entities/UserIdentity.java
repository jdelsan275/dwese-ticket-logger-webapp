package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * La clase `UserIdentity` representa una entidad que modela la identidad de un
 * usuario en el sistema, vinculada a un proveedor de autenticación externo.
 * Contiene campos para almacenar información del proveedor, como el nombre del proveedor,
 * el identificador del usuario en el proveedor, el nombre de usuario del proveedor, el correo electrónico,
 * la URL del avatar y las fechas de vinculación y último inicio de sesión.
 *
 * Las anotaciones de Lombok ayudan a reducir el código repetitivo al generar automáticamente
 * métodos comunes como getters y setters.
 */
@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "user_identities", uniqueConstraints = @UniqueConstraint(columnNames = {"provider", "provider_user_id"}))
public class UserIdentity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String provider;

    @Column(name = "provider_user_id", nullable = false, length = 100)
    private String providerUserId;

    @Column(name = "provider_username", length = 100)
    private String providerUsername;

    @Column(length = 150)
    private String email;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Builder.Default
    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt = LocalDateTime.now();

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;
}
