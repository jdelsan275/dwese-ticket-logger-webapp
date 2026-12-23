package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import lombok.Getter;

import java.util.Map;

/**
 * Clase abstracta que representa la información del usuario obtenida de un proveedor OAuth2.
 * Proporciona métodos abstractos para acceder a los atributos del usuario, como el ID, nombre de usuario, correo electrónico, verificación del correo, nombre completo y URL del avatar.
 * Las clases concretas que extienden de esta clase deben implementar estos métodos según las especificaciones del proveedor OAuth2 correspondiente.
 */
@Getter
public abstract class OAuth2UserInfo {
    protected final Map<String, Object> attributes;

    protected OAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public abstract String getProvider();
    public abstract String getId();
    public abstract String getUsername();
    public abstract String getEmail();
    public abstract boolean isEmailVerified();
    public abstract String getName();
    public abstract String getAvatarUrl();
}
