package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.controllers;

import jakarta.validation.Valid;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.repositories.RegionRepository;
import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.entities.Region;

import org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.dao.DataAccessException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador que maneja las operaciones CRUD para la entidad `Region`.
 * Utiliza `RegionRepository` para interactuar con la base de datos.
 */
@Controller
@RequestMapping("/regions")
public class RegionController {
    private static final Logger logger = LoggerFactory.getLogger(RegionController.class);

    // Repository para gestionar las operaciones de las regiones en la base de datos
    @Autowired
    private RegionRepository regionRepository;

    // Fuente de mensajes para internacionalización y mensajes de error
    @Autowired
    private MessageSource messageSource;

    // Servicio para gestionar el almacenamiento de archivos (imágenes)
    @Autowired
    private FileStorageService fileStorageService;

    /**
     * Lista todas las regiones y las pasa como atributo al modelo para que sean
     * accesibles en la vista `region.html`.
     *
     * @param model Objeto del modelo para pasar datos a la vista.
     * @return El nombre de la plantilla Thymeleaf para renderizar la lista de
    regiones.
     */
    @GetMapping
    public String listRegions(Model model) {
        logger.info("Solicitando la lista de todas las regiones...");
        List<Region> listRegions = null;
        try {
            listRegions = regionRepository.findAll();
            logger.info("Se han cargado {} regiones.", listRegions.size());
        } catch (DataAccessException e) {
            logger.error("Error al listar las regiones: {}", e.getMessage());
            model.addAttribute("errorMessage", "Error al listar las regiones.");
        }
        model.addAttribute("listRegions", listRegions); // Pasar la lista de regiones al modelo
        return "regions/region"; // Nombre de la plantilla Thymeleaf a renderizar
    }

    /**
     * Muestra el formulario para crear una nueva región.
     *
     * @param model Modelo para pasar datos a la vista.
     * @return El nombre de la plantilla Thymeleaf para el formulario.
     */
    @GetMapping("/new")
    public String showNewForm(Model model) {
        logger.info("Mostrando formulario para nueva región.");
        model.addAttribute("region", new Region()); // Crear un nuevo objeto Region
        return "regions/region-form"; // Nombre de la plantilla Thymeleaf para el formulario
    }

    /**
     * Muestra el formulario para editar una región existente.
     *
     * @param id    ID de la región a editar.
     * @param model Modelo para pasar datos a la vista.
     * @return El nombre de la plantilla Thymeleaf para el formulario.
     */
    @GetMapping("/edit")
    public String showEditForm(@RequestParam("id") Long id, Model model) {
        logger.info("Mostrando formulario de edición para la región con ID {}", id);
        try {
            Optional<Region> regionOpt = regionRepository.findById(id);
            if (regionOpt.isEmpty()) {
                logger.warn("No se encontró la región con ID {}", id);
                model.addAttribute("errorMessage", "No se encontró la región con ID " + id);
                return "redirect:/regions"; // Redirigir a la lista de regiones si no se encuentra la región
            }
            model.addAttribute("region", regionOpt.get());
        } catch (DataAccessException e) {
            logger.error("Error al obtener la región con ID {}: {}", id, e.getMessage());
            model.addAttribute("errorMessage", "Error al obtener la región.");
            return "redirect:/regions";
        }
        return "regions/region-form"; // Nombre de la plantilla Thymeleaf para el formulario
    }

    /**
     * Inserta una nueva región en la base de datos.
     *
     * @param region              Objeto que contiene los datos del formulario.
     * @param imageFile           Archivo de imagen subido para la región.
     * @param redirectAttributes  Atributos para mensajes flash de redirección.
     * @return Redirección a la lista de regiones.
     */
    @PostMapping("/insert")
    public String insertRegion(@Valid @ModelAttribute("region") Region region,
                               BindingResult result, @RequestParam("imageFile") MultipartFile imageFile, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Insertando nueva región con código {}", region.getCode());
        try {
            if (result.hasErrors()) {
                return "regions/region-form"; // Si hay errores de validación, volver al formulario
            }
            if (regionRepository.existsRegionByCode(region.getCode())) {
                logger.warn("El código de la región {} ya existe.", region.getCode());
                result.rejectValue("code", "msg.region-controller.insert.codeExist");
                return "regions/region-form"; // Volver al formulario si el código ya existe
            }
            // Guardar la imagen subida
            if (!imageFile.isEmpty()) {
                String fileName = fileStorageService.saveFile(imageFile);
                if (fileName != null) {
                    region.setImage(fileName); // Guardar el nombre del archivo en la entidad
                } else {
                    redirectAttributes.addFlashAttribute("errorMessage", "Error al guardar la imagen.");
                    return "redirect:/regions/new";
                }
            }
            regionRepository.save(region);
            logger.info("Región {} insertada con éxito.", region.getCode());
        } catch (DataAccessException e) {
            logger.error("Error al insertar la región {}: {}", region.getCode(), e.getMessage());
            String errorMessage = messageSource.getMessage(
                    "msg.region-controller.insert.error", null, locale);
            redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
        }
        return "redirect:/regions"; // Redirigir a la lista de regiones
    }

    /**
     * Actualiza una región existente en la base de datos.
     *
     * @param region              Objeto que contiene los datos del formulario.
     * @param imageFile           Archivo de imagen subido para la región.
     * @param redirectAttributes  Atributos para mensajes flash de redirección.
     * @return Redirección a la lista de regiones.
     */
    @PostMapping("/update")
    public String updateRegion(@Valid @ModelAttribute("region") Region region,
                               BindingResult result, @RequestParam("imageFile") MultipartFile imageFile, RedirectAttributes redirectAttributes, Locale locale) {
        logger.info("Actualizando región con ID {}", region.getId());
        try {
            if (result.hasErrors()) {
                return "regions/region-form"; // Si hay errores de validación, volver al formulario
            }
            if (regionRepository.existsRegionByCodeAndNotId(region.getCode(), region.getId())) {
                logger.warn("El código de la región {} ya existe para otra región.", region.getCode());
                result.rejectValue("code", "msg.region-controller.update.codeExist");
                return "regions/region-form";
            }
            Optional<Region> regionOpt = regionRepository.findById(region.getId());
            if (regionOpt.isEmpty()) {
                logger.warn("No se encontró la región con ID {}", region.getId());
                String errorMessage = messageSource.getMessage(
                        "msg.region-controller.update.notFound", null, locale);
                redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
                return "redirect:/regions"; // Redirigir a la lista de regiones si no se encuentra la región
            }
            Region existingRegion = regionOpt.get();
            existingRegion.setCode(region.getCode());
            existingRegion.setName(region.getName());

            // Solo si se sube una imagen nueva se sustituye la anterior; si no, se conserva
            String oldImage = existingRegion.getImage();
            boolean imageReplaced = false;
            if (!imageFile.isEmpty()) {
                String fileName = fileStorageService.saveFile(imageFile);
                if (fileName != null) {
                    existingRegion.setImage(fileName); // Guardar el nombre del archivo en la entidad
                    imageReplaced = true;
                }
            }
            regionRepository.save(existingRegion);
            // La imagen antigua se borra del disco solo cuando la nueva ya está guardada
            if (imageReplaced && oldImage != null && !oldImage.isEmpty()) {
                fileStorageService.deleteFile(oldImage);
            }
            logger.info("Región con ID {} actualizada con éxito.", region.getId());
        } catch (DataAccessException e) {
            logger.error("Error al actualizar la región con ID {}: {}", region.getId(), e.getMessage());
            String errorMessage = messageSource.getMessage(
                    "msg.region-controller.update.error", null, locale);
            redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
        }
        return "redirect:/regions"; // Redirigir a la lista de regiones
    }

    /**
     * Elimina una región de la base de datos.
     *
     * @param id                 ID de la región a eliminar.
     * @param redirectAttributes Atributos para mensajes flash de redirección.
     * @return Redirección a la lista de regiones.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/delete")
    public String deleteRegion(@RequestParam("id") Long id, RedirectAttributes redirectAttributes) {
        logger.info("Eliminando región con ID {}", id);
        try {
            Optional<Region> regionOpt = regionRepository.findById(id);
            if (regionOpt.isPresent()) {
                String image = regionOpt.get().getImage();
                regionRepository.deleteById(id);
                // Eliminar la imagen asociada a la región si existe
                if (image != null && !image.isEmpty()) {
                    fileStorageService.deleteFile(image);
                }
                logger.info("Región con ID {} eliminada con éxito.", id);
            } else {
                logger.warn("No se encontró la región con ID {} para eliminar.", id);
            }
        } catch (DataAccessException e) {
            logger.error("Error al eliminar la región con ID {}: {}", id, e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error al eliminar la región.");
        }
        return "redirect:/regions"; // Redirigir a la lista de regiones
    }
}
