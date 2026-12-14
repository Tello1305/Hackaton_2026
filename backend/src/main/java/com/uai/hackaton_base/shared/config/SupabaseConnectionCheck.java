package com.uai.hackaton_base.shared.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Solo actúa con el perfil "supabase". Antes de conectar comprueba que los tres datos de conexión
 * existen y están bien copiados, y si no, detiene el arranque con un mensaje que dice qué corregir.
 * Sin esta comprobación el fallo aparece como un error largo que no menciona la causa.
 */
@Configuration
@Profile("supabase")
public class SupabaseConnectionCheck {

    private static final List<String> REQUIRED =
            List.of("SUPABASE_DB_URL", "SUPABASE_DB_USER", "SUPABASE_DB_PASSWORD");

    private static final String WHERE = "Están en el panel de Supabase: botón \"Connect\" > \"Session pooler\" > pestaña JDBC. "
            + "Van en el archivo backend/.env (en local) o en las variables de entorno del servidor (al desplegar).";

    @Bean
    static BeanFactoryPostProcessor supabaseConnectionValidator(Environment environment) {
        return beanFactory -> {
            List<String> missing = REQUIRED.stream()
                    .filter(name -> !StringUtils.hasText(environment.getProperty(name)))
                    .toList();
            if (!missing.isEmpty()) {
                throw new IllegalStateException("Faltan datos para conectar con Supabase: "
                        + String.join(", ", missing) + ". " + WHERE);
            }

            String url = environment.getProperty("SUPABASE_DB_URL", "").trim();
            if (!url.startsWith("jdbc:postgresql://")) {
                throw new IllegalStateException("SUPABASE_DB_URL debe empezar por jdbc:postgresql:// "
                        + "(en el panel de Supabase elige la pestaña JDBC, no la URI). " + WHERE);
            }
            if (url.contains(":6543")) {
                throw new IllegalStateException("SUPABASE_DB_URL usa el puerto 6543 (\"Transaction pooler\"), "
                        + "que no funciona con este backend. Copia la de \"Session pooler\", con puerto 5432.");
            }
            if (url.contains("user=") || url.contains("password=")) {
                throw new IllegalStateException("SUPABASE_DB_URL no debe incluir usuario ni contraseña: "
                        + "borra todo lo que va desde el signo ? y ponlos en SUPABASE_DB_USER y SUPABASE_DB_PASSWORD.");
            }
        };
    }
}
