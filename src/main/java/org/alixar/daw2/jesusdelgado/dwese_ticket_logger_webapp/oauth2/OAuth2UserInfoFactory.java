package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.oauth2;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fábrica para crear instancias de OAuth2UserInfo según el proveedor OAuth2.
 * Proporciona un method estático para obtener la información del usuario a partir del registrationId y el objeto OAuth2User.
 * Dependiendo del proveedor, se devuelve una instancia específica de OAuth2UserInfo (por ejemplo, FacebookUserInfo, TwitchUserInfo o GenericUserInfo).
 */
public class OAuth2UserInfoFactory {
    public static OAuth2UserInfo from(String registrationId, OAuth2User oAuth2User) {
        String id = registrationId == null ? "" : registrationId.trim().toLowerCase();
        Map<String, Object> attrs = new LinkedHashMap<>(oAuth2User.getAttributes());

        if (oAuth2User instanceof OidcUser oidcUser) {
            oidcUser.getClaims();
            attrs.putAll(oidcUser.getClaims());
            if (oidcUser.getUserInfo() != null) {
                oidcUser.getUserInfo();
                attrs.putAll(oidcUser.getUserInfo().getClaims());
            }
        }

        return switch (id) {
            case "facebook" -> new FacebookUserInfo(attrs);
            case "twitch" -> new TwitchUserInfo(attrs);
            default -> new GenericUserInfo(id, oAuth2User.getName(), attrs);
        };
    }
}
