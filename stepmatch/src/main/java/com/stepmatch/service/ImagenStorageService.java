package com.stepmatch.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImagenStorageService {

    private static final long TAMANO_MAXIMO = 5 * 1024 * 1024;
    private static final int ANCHO_MAXIMO = 6000;
    private static final int ALTO_MAXIMO = 6000;
    private static final long PIXELES_MAXIMOS = 20_000_000;

    @Getter
    private final Path directorio;

    public ImagenStorageService(@Value("${stepmatch.upload.dir:uploads}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("La imagen no puede superar los 5 MB.");
        }

        String extensionOriginal = extension(archivo.getOriginalFilename());
        if (!extensionOriginal.equals("jpg") && !extensionOriginal.equals("jpeg")
                && !extensionOriginal.equals("png")) {
            throw new IllegalArgumentException("Selecciona una imagen JPG o PNG.");
        }

        Path destino = null;
        try (ImageInputStream entrada = ImageIO.createImageInputStream(archivo.getInputStream())) {
            if (entrada == null) {
                throw new IllegalArgumentException("El archivo seleccionado no es una imagen JPG o PNG válida.");
            }
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new IllegalArgumentException("El archivo seleccionado no es una imagen JPG o PNG válida.");
            }

            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("jpeg") && !formato.equals("jpg") && !formato.equals("png")) {
                    throw new IllegalArgumentException("Selecciona una imagen JPG o PNG.");
                }
                if (formato.equals("jpeg") || formato.equals("jpg")) {
                    if (!extensionOriginal.equals("jpg") && !extensionOriginal.equals("jpeg")) {
                        throw new IllegalArgumentException("La extensión del archivo no coincide con su formato.");
                    }
                    formato = "jpg";
                } else if (!extensionOriginal.equals("png")) {
                    throw new IllegalArgumentException("La extensión del archivo no coincide con su formato.");
                }

                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if (ancho <= 0 || alto <= 0 || ancho > ANCHO_MAXIMO || alto > ALTO_MAXIMO
                        || (long) ancho * alto > PIXELES_MAXIMOS) {
                    throw new IllegalArgumentException("La imagen tiene dimensiones demasiado grandes.");
                }

                BufferedImage imagen;
                try {
                    imagen = lector.read(0);
                } catch (IOException e) {
                    throw new IllegalArgumentException("La imagen seleccionada está dañada o no se puede leer.", e);
                }
                if (imagen == null) {
                    throw new IllegalArgumentException("No se pudo leer la imagen seleccionada.");
                }

                Files.createDirectories(directorio);
                String nombre = UUID.randomUUID() + "." + formato;
                destino = directorio.resolve(nombre);
                if (!ImageIO.write(imagen, formato.equals("jpg") ? "jpeg" : formato, destino.toFile())) {
                    throw new IOException("No hay un codificador disponible para guardar la imagen.");
                }
                return "/uploads/" + nombre;
            } finally {
                lector.dispose();
            }
        } catch (IllegalArgumentException e) {
            if (destino != null) {
                Files.deleteIfExists(destino);
            }
            throw e;
        } catch (IOException e) {
            if (destino != null) {
                Files.deleteIfExists(destino);
            }
            throw e;
        }
    }

    private static String extension(String nombre) {
        if (nombre == null) {
            return "";
        }
        int separador = Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\'));
        int punto = nombre.lastIndexOf('.');
        return punto > separador ? nombre.substring(punto + 1).toLowerCase(Locale.ROOT) : "";
    }
}
