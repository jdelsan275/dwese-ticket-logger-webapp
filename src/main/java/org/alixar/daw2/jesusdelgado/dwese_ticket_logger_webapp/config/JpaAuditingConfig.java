package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;


/**
 * Habilita la auditoría automática de JPA, necesaria para que los campos
 * anotados con @CreatedDate y @LastModifiedDate se rellenen automáticamente
 * al crear o modificar un registro.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
