package com.museo.shanghai.service;

import com.museo.shanghai.entity.ImagenExposicion;
import com.museo.shanghai.entity.Exposicion;
import com.museo.shanghai.exception.NoEncontrado;
import com.museo.shanghai.exception.OperacionInvalida;
import com.museo.shanghai.repository.ImagenesExposicion;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ImagenesCatalogo {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELES = 20_000_000;
    private static final Set<String> ANTERIORES = Set.of("cosmos", "luna", "tierra", "ton618");
    private final ImagenesExposicion imagenes;

    public ImagenesCatalogo(ImagenesExposicion imagenes) {
        this.imagenes = imagenes;
    }

    ImagenExposicion preparar(MultipartFile archivo) {
        if (archivo.isEmpty()) {
            throw new OperacionInvalida("La imagen seleccionada está vacía.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new OperacionInvalida("La imagen debe pesar como máximo 5 MB.");
        }

        try {
            var imagen = new ImagenExposicion();
            imagen.datos = archivo.getBytes();
            imagen.tipo = detectarTipo(imagen.datos);
            String nombre = archivo.getOriginalFilename().replace('\\', '/');
            nombre = nombre.substring(nombre.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
            imagen.nombre = nombre.isBlank() ? "imagen" : nombre.substring(0, Math.min(nombre.length(), 255));
            return imagen;
        } catch (IOException | RuntimeException error) {
            if (error instanceof OperacionInvalida validacion) {
                throw validacion;
            }
            throw new OperacionInvalida("Selecciona una imagen JPG, PNG o WebP válida.");
        }
    }

    private String detectarTipo(byte[] datos) throws IOException {
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(datos))) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new IOException("Sin lector de imagen");
            }
            ImageReader lector = lectores.next();
            try {
                String tipo = switch (lector.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg", "jpg" -> "image/jpeg";
                    case "png" -> "image/png";
                    case "webp" -> "image/webp";
                    default -> throw new IOException("Formato no admitido");
                };
                var advertencia = new AtomicBoolean();
                lector.addIIOReadWarningListener((origen, mensaje) -> advertencia.set(true));
                lector.setInput(entrada, true, true);
                if ((long) lector.getWidth(0) * lector.getHeight(0) > MAX_PIXELES) {
                    throw new OperacionInvalida("La imagen debe tener como máximo 20 megapíxeles.");
                }
                if (lector.read(0) == null || advertencia.get()) {
                    throw new IOException("Imagen incompleta");
                }
                return tipo;
            } finally {
                lector.dispose();
            }
        }
    }

    void guardar(long exposicionId, ImagenExposicion imagen) {
        imagen.exposicionId = exposicionId;
        imagenes.save(imagen);
    }

    ImagenExposicion consultar(Exposicion exposicion) {
        return imagenes.findById(exposicion.id).orElseGet(() -> anterior(exposicion.imagen));
    }

    private ImagenExposicion anterior(String clave) {
        if (clave == null || !ANTERIORES.contains(clave)) {
            throw new NoEncontrado();
        }
        for (String extension : new String[]{"webp", "jpg", "jpeg", "png"}) {
            String nombre = clave + "." + extension;
            var recurso = new ClassPathResource("static/img/" + nombre);
            if (recurso.exists()) {
                try (var entrada = recurso.getInputStream()) {
                    var imagen = new ImagenExposicion();
                    imagen.datos = entrada.readAllBytes();
                    imagen.tipo = detectarTipo(imagen.datos);
                    imagen.nombre = nombre;
                    return imagen;
                } catch (IOException error) {
                    throw new NoEncontrado();
                }
            }
        }
        throw new NoEncontrado();
    }
}
