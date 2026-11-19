package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Contrato con todas las operaciones disponibles sobre la tabla provinces.
 */
public interface ProvinceRepository extends JpaRepository<Province, Long> {
    @Query("SELECT COUNT(p) > 0 FROM Province p WHERE p.code = :code")
    boolean existsProvinceByCode(@Param("code") String code);
    @Query("SELECT COUNT(p) > 0 FROM Province p WHERE p.code = :code AND p.id != :id")
    boolean existsProvinceByCodeAndNotId(@Param("code") String code, @Param("id") Long id);
}