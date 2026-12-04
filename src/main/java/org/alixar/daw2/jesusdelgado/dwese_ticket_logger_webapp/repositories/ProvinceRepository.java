package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Province;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Contrato con todas las operaciones disponibles sobre la tabla provinces.
 */
public interface ProvinceRepository extends JpaRepository<Province, Long>, JpaSpecificationExecutor<Province> {
    @Query("SELECT COUNT(r) > 0 FROM Province r WHERE r.code = :code")
    boolean existsProvinceByCode(@Param("code") String code);

    @Query("SELECT COUNT(r) > 0 FROM Province r WHERE r.code = :code AND r.id != :id")
    boolean existsProvinceByCodeAndNotId(@Param("code") String code, @Param("id") Long id);

    /**
     * Consulta derivada: filtra por el id de la región, paginada.
     */
    Page<Province> findByRegionId(Long regionId, Pageable pageable);

    /**
     * Consulta derivada: busca por nombre (contiene, sin distinguir mayúsculas), paginada.
     * Se mantiene como ejemplo de UD05-5 (apartado 3), aunque el controlador usa
     * Specifications para poder combinarla con el filtro de región.
     */
    Page<Province> findByNameContainingIgnoreCase(String name, Pageable pageable);

    /**
     * Alternativa con @Query y condiciones opcionales (UD05-5, apartado 4):
     * combina nombre y región en una sola consulta JPQL, tratando cada
     * parámetro null como "sin restricción".
     */
    @Query("SELECT p FROM Province p WHERE (:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND (:regionId IS NULL OR p.region.id = :regionId)")
    Page<Province> search(@Param("name") String name, @Param("regionId") Long regionId, Pageable pageable);
}