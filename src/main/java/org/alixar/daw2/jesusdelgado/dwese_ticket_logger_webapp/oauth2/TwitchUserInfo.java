package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import java.util.Map;

/**
 * Clase que representa la información del usuario obtenida de Twitch.
 * Esta clase extiende de OAuth2UserInfo y proporciona métodos específicos para acceder a los atributos del usuario de Twitch.
 * Se encarga de extraer información como el ID del usuario, nombre de usuario, correo electrónico, verificación del correo, nombre completo y URL del avatar.
 * Los atributos se obtienen del mapa de atributos proporcionado por el proveedor OAuth2 (Twitch).
 */
public class TwitchUserInfo extends OAuth2UserInfo {
    public TwitchUserInfo(Map<String, Object> attributes) { super(attributes); }

    @Override
    public String getProvider() {
        return "twitch";
    }

    @Override
    public String getId() {
        return String.valueOf(attributes.get("sub"));
    }

    @Override
    public String getUsername() {
        Object preferred = attributes.get("preferred_username");
        return preferred != null ? String.valueOf(preferred) : getEmail();
    }

    @Override
    public String getEmail() {
        Object email = attributes.get("email");
        return (email instanceof String str && !str.isBlank()) ? str.trim().toLowerCase() : null;
    }

    @Override
    public boolean isEmailVerified() {
        if (getEmail() == null) {
            return false;
        }
        Object verified = attributes.get("email_verified");
        return Boolean.TRUE.equals(verified) || "true".equalsIgnoreCase(String.valueOf(verified));
    }

    @Override
    public String getName() {
        Object name = attributes.get("name");
        return name != null ? String.valueOf(name) : getUsername();
    }

    @Override
    public String getAvatarUrl() {
        for (String key : new String[]{"picture", "profile_image_url", "avatar_url"}) {
            Object val = attributes.get(key);
            if (val instanceof String str && !str.isBlank()) {
                return str;
            }
        }
        return null;
    }
}
