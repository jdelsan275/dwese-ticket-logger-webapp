package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers;

import jakarta.validation.Valid;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.ProvinceRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.ProvinceSpecifications;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.RegionRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Province;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador que maneja las operaciones CRUD para la entidad `Province`.
 * Utiliza `ProvinceRepository` para las provincias y `RegionRepository` para rellenar el desplegable de regiones.
 */
@Controller
@RequestMapping("/provinces")
public class ProvinceController {
    private static final Logger logger = LoggerFactory.getLogger(ProvinceController.class);

    // Repository para gestionar las operaciones de las provincias en la base de datos
    @Autowired
    private ProvinceRepository provinceRepository;

    // Repository para gestionar las operaciones de las regiones en la base de datos
    @Autowired
    private RegionRepository regionRepository;

    // MessageSource para la internacionalización de mensajes
    @Autowired
    private MessageSource messageSource;

    /**
     * Lista las provincias ordenadas, paginadas y filtradas opcionalmente por
     * nombre y/o región (ver UD05-5: Ordenación y filtrado de entidades).
     */
    @GetMapping
    public String listProvinces(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long regionId,
            @RequestParam(defaultValue = "name") String sortField,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model, Locale locale) {
        logger.info("Listando provincias: name={}, regionId={}, sort={} {}, page={}",
                name, regionId, sortField, sortDir, page);
        Page<Province> pageProvinces = null;
        try {
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortField);
            Pageable pageable = PageRequest.of(page, size, sort);
            Specification<Province> spec = ProvinceSpecifications.hasName(name)
                    .and(ProvinceSpecifications.hasRegion(regionId));
            pageProvinces = provinceRepository.findAll(spec, pageable);
            model.addAttribute("listRegions", regionRepository.findAll());
        } catch (DataAccessException e) {
            logger.error("Error al listar las provincias: {}", e.getMessage());
            model.addAttribute("errorMessage", messageSource.getMessage("msg.province-controller.list.error", null, locale));
        }
        model.addAttribute("pageProvinces", pageProvinces);
        model.addAttribute("name", name);
        model.addAttribute("regionId", regionId);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);
        return "provinces/province";
    }

    /**
     * Muestra el formulario para crear una nueva provincia.
     */
    @GetMapping("/new")
    public String showNewForm(Model model, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Mostrando formulario para nueva provincia.");
        Province province = new Province();
        province.setRegion(new Region()); // Región vacía para que el formulario pueda enlazar region.id
        model.addAttribute("province", province);
        return loadRegionsAndShowForm(model, redirectAttributes, locale);
    }

    /**
     * Muestra el formulario para editar una provincia existente.
     */
    @GetMapping("/edit")
    public String showEditForm(@RequestParam("id") Long id, Model model,
                               RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Mostrando formulario de edición para la provincia con ID {}", id);
        try {
            Optional<Province> provinceOpt = provinceRepository.findById(id);
            if (provinceOpt.isEmpty()) {
                logger.warn("No se encontró la provincia con ID {}", id);
                redirectAttributes.addFlashAttribute("errorMessage",
                        messageSource.getMessage("msg.province-controller.edit.notFound", null, locale));
                return "redirect:/provinces";
            }
            model.addAttribute("province", provinceOpt.get());
        } catch (DataAccessException e) {
            logger.error("Error al obtener la provincia con ID {}: {}", id, e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    messageSource.getMessage("msg.province-controller.edit.error", null, locale));
            return "redirect:/provinces";
        }
        return loadRegionsAndShowForm(model, redirectAttributes, locale);
    }

    /**
     * Inserta una nueva provincia en la base de datos.
     */
    @PostMapping("/insert")
    public String insertProvince(@Valid @ModelAttribute("province") Province province, BindingResult result,
                                 Model model, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Insertando nueva provincia con código {}", province.getCode());
        try {
            checkRegionSelected(province, result);
            if (result.hasErrors()) {
                return loadRegionsAndShowForm(model, redirectAttributes, locale);
            }
            if (provinceRepository.existsProvinceByCode(province.getCode())) {
                logger.warn("El código de la provincia {} ya existe.", province.getCode());
                result.rejectValue("code", "msg.province-controller.insert.codeExist");
                return loadRegionsAndShowForm(model, redirectAttributes, locale);
            }
            provinceRepository.save(province);
            logger.info("Provincia {} insertada con éxito.", province.getCode());
        } catch (DataAccessException e) {
            logger.error("Error al insertar la provincia {}: {}", province.getCode(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    messageSource.getMessage("msg.province-controller.insert.error", null, locale));
        }
        return "redirect:/provinces";
    }

    /**
     * Actualiza una provincia existente en la base de datos.
     */
    @PostMapping("/update")
    public String updateProvince(@Valid @ModelAttribute("province") Province province, BindingResult result,
                                 Model model, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Actualizando provincia con ID {}", province.getId());
        try {
            checkRegionSelected(province, result);
            if (result.hasErrors()) {
                return loadRegionsAndShowForm(model, redirectAttributes, locale);
            }
            if (provinceRepository.existsProvinceByCodeAndNotId(province.getCode(), province.getId())) {
                logger.warn("El código de la provincia {} ya existe para otra provincia.", province.getCode());
                result.rejectValue("code", "msg.province-controller.update.codeExist");
                return loadRegionsAndShowForm(model, redirectAttributes, locale);
            }
            provinceRepository.save(province);
            logger.info("Provincia con ID {} actualizada con éxito.", province.getId());
        } catch (DataAccessException e) {
            logger.error("Error al actualizar la provincia con ID {}: {}", province.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    messageSource.getMessage("msg.province-controller.update.error", null, locale));
        }
        return "redirect:/provinces";
    }

    /**
     * Elimina una provincia de la base de datos.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/delete")
    public String deleteProvince(@RequestParam("id") Long id, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Eliminando provincia con ID {}", id);
        try {
            provinceRepository.deleteById(id);
            logger.info("Provincia con ID {} eliminada con éxito.", id);
        } catch (DataAccessException e) {
            logger.error("Error al eliminar la provincia con ID {}: {}", id, e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    messageSource.getMessage("msg.province-controller.delete.error", null, locale));
        }
        return "redirect:/provinces";
    }

    /**
     * Comprueba que en el formulario se ha elegido una región.
     * Si se deja la opción "-- Selecciona una región --", llega una Region con id null.
     */
    private void checkRegionSelected(Province province, BindingResult result) {
        if (province.getRegion() == null || province.getRegion().getId() == null) {
            result.rejectValue("region.id", "msg.province.region.notNull");
        }
    }

    /**
     * Carga las regiones para el desplegable y devuelve la vista del formulario.
     * Si no se pueden cargar, vuelve al listado con un mensaje de error.
     */
    private String loadRegionsAndShowForm(Model model, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            model.addAttribute("listRegions", regionRepository.findAll());
            return "provinces/province-form";
        } catch (DataAccessException e) {
            logger.error("Error al cargar las regiones para el formulario: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    messageSource.getMessage("msg.province-controller.regions.error", null, locale));
            return "redirect:/provinces";
        }
    }
}
