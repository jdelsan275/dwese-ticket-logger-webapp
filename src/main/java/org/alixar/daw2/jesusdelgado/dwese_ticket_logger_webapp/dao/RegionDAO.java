package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.dao;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Region;
import java.sql.SQLException;
import java.util.List;

public interface RegionDAO {
    List<Region> listAllRegions();
    void insertRegion(Region region);
    void updateRegion(Region region);
    void deleteRegion(long id);
    Region getRegionById(long id);
    boolean existsRegionByCode(String code);
    boolean existsRegionByCodeAndNotId(String code, long id);
}
