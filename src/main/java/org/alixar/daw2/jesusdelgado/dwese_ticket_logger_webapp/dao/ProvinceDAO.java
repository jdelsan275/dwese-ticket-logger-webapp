package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.dao;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Province;

import java.util.List;

/**
 * Contrato con todas las operaciones disponibles sobre la tabla provinces.
 */
public interface ProvinceDAO {
    List<Province> listAllProvinces();
    void insertProvince(Province province);
    void updateProvince(Province province);
    void deleteProvince(long id);
    Province getProvinceById(long id);
    boolean existsProvinceByCode(String code);
    boolean existsProvinceByCodeAndNotId(String code, long id);
}