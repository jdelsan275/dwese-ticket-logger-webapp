package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import java.io.Serializable;

/**
 * Clase que representa un registro pendiente de un usuario OAuth2.
 * Contiene información relevante del usuario obtenida del proveedor OAuth2 antes de completar el registro.
 * Esta clase se utiliza para almacenar temporalmente los datos del usuario en la sesión antes de crear una cuenta en la aplicación.
 */
public record PendingOAuth2Registration(
        String provider,
        String providerUserId,
        String providerUsername,
        String name,
        String email,
        boolean emailVerified,
        String avatarUrl
) implements Serializable {
    public static PendingOAuth2Registration from(OAuth2UserInfo info) {
        return new PendingOAuth2Registration(
                info.getProvider(),
                info.getId(),
                info.getUsername(),
                info.getName(),
                info.getEmail(),
                info.isEmailVerified(),
                info.getAvatarUrl()
        );
    }
}
