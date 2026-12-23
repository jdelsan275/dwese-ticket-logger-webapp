package org.alixar.daw2.jesusdelgado.dwese_ticket_logger_webapp.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    // Variable de entorno para la ruta de almacenamiento
    @Value("${UPLOAD_PATH}")
    private String uploadPath;

    private static final List<String> EXTENSIONES_PERMITIDAS = List.of("jpg", "jpeg", "png", "gif");

    /**
     * Guarda un archivo en el sistema de archivos y devuelve el nombre del archivo guardado.
     *
     * @param file El archivo a guardar.
     * @return El nombre del archivo guardado o null si ocurre un error.
     */
    public String saveFile(MultipartFile file) {
        try {
            // Generar un nombre único para el archivo
            String fileExtension = getFileExtension(file.getOriginalFilename());
            if (!EXTENSIONES_PERMITIDAS.contains(fileExtension.toLowerCase())) {
                log.error("Extensión de archivo no permitida: {}", fileExtension);
                return null;
            }
            String uniqueFileName = UUID.randomUUID() + "." + fileExtension;

            // Ruta completa del archivo
            Path filePath = Paths.get(uploadPath + File.separator + uniqueFileName);

            // Crear los directorios si no existen
            Files.createDirectories(filePath.getParent());

            // Guardar el archivo en la ruta
            Files.write(filePath, file.getBytes());

            log.info("Archivo {} guardado con éxito.", uniqueFileName);
            return uniqueFileName; // Devolver el nombre del archivo para guardarlo en la base de datos
        } catch (IOException e) {
            log.error("Error al guardar el archivo: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Elimina un archivo del sistema de archivos.
     *
     * @param fileName El nombre del archivo a eliminar.
     */
    public void deleteFile(String fileName) {
        try {
            Path filePath = Paths.get(uploadPath, fileName);
            Files.deleteIfExists(filePath);
            log.info("Archivo {} eliminado con éxito.", fileName);
        } catch (IOException e) {
            log.error("Error al eliminar el archivo {}: {}", fileName, e.getMessage());
        }
    }

    /**
     * Obtiene la extensión del archivo.
     *
     * @param fileName El nombre del archivo.
     * @return La extensión del archivo o una cadena vacía si no tiene extensión.
     */
    private String getFileExtension(String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf(".") + 1);
        } else {
            return ""; // Sin extensión
        }
    }
}
