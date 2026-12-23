package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Clase de configuración para habilitar la gestión de recursos estáticos en
 Spring MVC.
 * Permite servir archivos desde un directorio externo utilizando las propiedades
 del sistema
 * cargadas desde el archivo .env.
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${UPLOAD_PATH}") private String uploadPath;


    /**
     * Configura los manejadores de recursos estáticos.
     * Registra un ResourceHandler para servir archivos desde un directorio externo especificado
     * por la variable de entorno UPLOAD_PATH.
     *
     * @param registry el registro de manejadores de recursos
     */
    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        // Verificar si la variable UPLOAD_PATH está configurada
        if (uploadPath != null && !uploadPath.isEmpty()) {
            log.info("UPLOAD_PATH configurado correctamente: {}", uploadPath);

            // Configurar Spring para servir archivos desde la ruta obtenida
            //Cuando el servidor reciba una solicitud que coincida con /uploads/**,
            // buscará el archivo en la ruta física uploadPath del sistema de archivos del servidor.
            registry.addResourceHandler("/uploads/**").addResourceLocations("file:" + uploadPath + "/");
        } else {
             log.error("La variable de entorno UPLOAD_PATH no está configurada o está vacía.");
        }
    }
}