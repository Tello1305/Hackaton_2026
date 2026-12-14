package com.uai.hackaton_base.modules.ai.application;

import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ServiceUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * Lee una foto o un PDF y devuelve sus datos ya ordenados en un objeto Java.
 * Sirve para evitar el tipeo manual: facturas, formularios, placas de equipos, reportes...
 *
 * Uso:  MiBorrador datos = extractionService.extract(archivo, MiBorrador.class, "Qué debe buscar la IA");
 */
@Service
public class ExtractionService {

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            "image/png", "image/jpeg", "image/webp", "image/gif", "application/pdf");

    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;

    private final ChatClient chatClient;
    private final AiSettings aiSettings;

    public ExtractionService(ChatClient.Builder chatClientBuilder, AiSettings aiSettings) {
        this.aiSettings = aiSettings;
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        Extraes datos de documentos e imágenes. Devuelves únicamente lo que aparece en el archivo.
                        Si un dato no aparece, dejas ese campo vacío. Nunca inventas valores.
                        """)
                .build();
    }

    public <T> T extract(MultipartFile file, Class<T> targetType, String instructions) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Adjunta un archivo");
        }
        String contentType = file.getContentType();
        if (contentType == null || !SUPPORTED_TYPES.contains(contentType)) {
            throw new BadRequestException("Formato no soportado. Usa una imagen (PNG, JPG, WEBP, GIF) o un PDF");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("El archivo supera el máximo de 10 MB");
        }
        aiSettings.requireConfigured();
        try {
            return chatClient.prompt()
                    .user(user -> user
                            .text(instructions)
                            .media(MimeType.valueOf(contentType), file.getResource()))
                    .call()
                    .entity(targetType);
        } catch (RuntimeException ex) {
            throw new ServiceUnavailableException(
                    "No se pudo leer el archivo con la IA. Revisa la clave de la IA y la conexión a internet", ex);
        }
    }
}
