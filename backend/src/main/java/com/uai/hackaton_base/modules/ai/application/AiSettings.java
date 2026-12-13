package com.uai.hackaton_base.modules.ai.application;

import com.uai.hackaton_base.modules.ai.application.dto.AiStatus;
import com.uai.hackaton_base.shared.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Sabe qué proveedor de IA está activo y si está listo para usarse.
 * La configuración vive en application.properties (sección "Inteligencia artificial").
 */
@Component
public class AiSettings {

    /** Valor de relleno de la clave: permite arrancar el backend sin tener una clave todavía. */
    static final String MISSING_KEY = "sin-configurar";

    private final String provider;
    private final String anthropicKey;
    private final String anthropicModel;
    private final String ollamaModel;

    public AiSettings(
            @Value("${spring.ai.model.chat:anthropic}") String provider,
            @Value("${spring.ai.anthropic.api-key:" + MISSING_KEY + "}") String anthropicKey,
            @Value("${spring.ai.anthropic.chat.model:}") String anthropicModel,
            @Value("${spring.ai.ollama.chat.model:}") String ollamaModel
    ) {
        this.provider = provider;
        this.anthropicKey = anthropicKey;
        this.anthropicModel = anthropicModel;
        this.ollamaModel = ollamaModel;
    }

    public AiStatus status() {
        boolean isOllama = "ollama".equalsIgnoreCase(provider);
        boolean configured = isOllama || !MISSING_KEY.equals(anthropicKey);
        String hint = configured
                ? null
                : "Falta la clave de la IA: define la variable de entorno ANTHROPIC_API_KEY y reinicia el backend";
        return new AiStatus(provider, isOllama ? ollamaModel : anthropicModel, configured, hint);
    }

    /** Corta con un mensaje claro antes de llamar al modelo si la IA no está configurada. */
    public void requireConfigured() {
        AiStatus status = status();
        if (!status.configured()) {
            throw new ServiceUnavailableException(status.hint());
        }
    }
}
