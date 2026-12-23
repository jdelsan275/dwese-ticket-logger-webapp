package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import java.util.Map;

/**
 * Clase que representa la información del usuario obtenida de un proveedor OAuth2 genérico.
 * Esta clase extiende de OAuth2UserInfo y proporciona métodos para acceder a los atributos del usuario de manera genérica.
 * Se encarga de extraer información como el ID del usuario, nombre de usuario, correo electrónico, verificación del correo, nombre completo y URL del avatar.
 * Los atributos se obtienen del mapa de atributos proporcionado por el proveedor OAuth2.
 */
public class GenericUserInfo extends OAuth2UserInfo {
    private final String provider;
    private final String fallbackName;

    public GenericUserInfo(String provider, String fallbackName, Map<String, Object> attributes) {
        super(attributes);
        this.provider = provider;
        this.fallbackName = fallbackName;
    }

    @Override
    public String getProvider() {
        return provider;
    }

    @Override
    public String getId() {
        Object id = attributes.getOrDefault("sub", attributes.get("id"));
        return id != null ? String.valueOf(id) : fallbackName;
    }

    @Override
    public String getUsername() {
        Object u = attributes.getOrDefault("preferred_username", attributes.getOrDefault("username", attributes.get("login")));
        return u != null ? String.valueOf(u) : fallbackName;
    }

    @Override
    public String getEmail() {
        Object email = attributes.get("email");
        if (email instanceof String s && !s.isBlank()) {
            return s.trim().toLowerCase();
        }
        return null;
    }

    @Override
    public boolean isEmailVerified() {
        Object verified = attributes.get("email_verified");
        if (verified instanceof Boolean b) {
            return b;
        }
        if (verified instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return getEmail() != null;
    }

    @Override
    public String getName() {
        Object n = attributes.get("name");
        return n != null ? String.valueOf(n) : getUsername();
    }

    @Override
    public String getAvatarUrl() {
        Object pic = attributes.getOrDefault("picture", attributes.get("avatar_url"));
        return pic != null ? String.valueOf(pic) : null;
    }
}
