package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Province;
import org.springframework.data.jpa.domain.Specification;

public class ProvinceSpecifications {
    private ProvinceSpecifications() {
        // Clase de utilidades: no se instancia.
    }

    public static Specification<Province> hasName(String name) {
        if (name == null || name.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Province> hasRegion(Long regionId) {
        if (regionId == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("region").get("id"), regionId);
    }
}
