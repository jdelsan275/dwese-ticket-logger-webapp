package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import java.util.Map;

/**
 * Clase que representa la información del usuario obtenida de Facebook.
 * Esta clase extiende de OAuth2UserInfo y proporciona métodos específicos para acceder a los atributos del usuario de Facebook.
 * Se encarga de extraer información como el ID del usuario, nombre de usuario, correo electrónico, verificación del correo, nombre completo y URL del avatar.
 * Los atributos se obtienen del mapa de atributos proporcionado por el proveedor OAuth2 (Facebook).
 */
public class FacebookUserInfo extends OAuth2UserInfo {
    public FacebookUserInfo(Map<String, Object> attributes) { super(attributes); }

    @Override
    public String getProvider() {
        return "facebook";
    }

    @Override
    public String getId() {
        return String.valueOf(attributes.get("id"));
    }

    @Override
    public String getUsername() {
        String name = getName();
        return (name != null && !name.isBlank()) ? name : getEmail();
    }

    @Override
    public String getEmail() {
        Object email = attributes.get("email");
        return (email instanceof String str && !str.isBlank()) ? str.trim().toLowerCase() : null;
    }

    @Override
    public boolean isEmailVerified() {
        return getEmail() != null;
    }

    @Override
    public String getName() {
        return (String) attributes.get("name");
    }

    @Override
    public String getAvatarUrl() {
        Object pictureObj = attributes.get("picture");
        if (pictureObj instanceof Map<?, ?> pictureMap) {
            Object dataObj = pictureMap.get("data");
            if (dataObj instanceof Map<?, ?> dataMap) {
                Object url = dataMap.get("url");
                if (url instanceof String urlStr && !urlStr.isBlank()) {
                    return urlStr;
                }
            }
        }
        return null;
    }
}
