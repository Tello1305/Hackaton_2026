package com.uai.hackaton_base.shared.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Solo actúa con el perfil "supabase". Prepara la conexión a partir de lo que se copia del panel de Supabase:
 *
 *   SUPABASE_DB_URL       la cadena JDBC de "Session pooler", pegada tal cual
 *   SUPABASE_DB_PASSWORD  la contraseña de la base de datos
 *   SUPABASE_DB_USER      opcional: si no está, se toma el usuario que viene dentro de la cadena
 *
 * Si falta algo o está mal copiado, detiene el arranque con un mensaje que dice qué corregir.
 * Sin esto el fallo aparece como un error largo que no menciona la causa.
 */
@Configuration
@Profile("supabase")
public class SupabaseConnectionSetup {

    private static final String WHERE = "Los datos están en el panel de Supabase: botón \"Connect\" > \"Session pooler\" > pestaña JDBC. "
            + "Van en el archivo backend/.env (en local) o en las variables de entorno del servidor (al desplegar).";

    /** El hueco que deja el panel donde iría la contraseña: [YOUR-PASSWORD], [YOUR-DATABASE-PASSWORD]... */
    private static final Pattern PASSWORD_PLACEHOLDER = Pattern.compile("^\\[.*\\]$");

    @Bean
    static BeanFactoryPostProcessor supabaseConnection(ConfigurableEnvironment environment) {
        return beanFactory -> {
            String rawUrl = text(environment, "SUPABASE_DB_URL");
            if (rawUrl.isEmpty()) {
                throw new IllegalStateException("Falta SUPABASE_DB_URL para conectar con Supabase. " + WHERE);
            }
            if (!rawUrl.startsWith("jdbc:postgresql://")) {
                throw new IllegalStateException("SUPABASE_DB_URL debe empezar por jdbc:postgresql:// "
                        + "(en el panel de Supabase elige la pestaña JDBC, no la URI). " + WHERE);
            }
            if (rawUrl.contains(":6543")) {
                throw new IllegalStateException("SUPABASE_DB_URL usa el puerto 6543 (\"Transaction pooler\"), "
                        + "que no funciona con este backend. Copia la de \"Session pooler\", con puerto 5432.");
            }

            // La cadena del panel trae el usuario y un hueco para la contraseña después del signo "?".
            Map<String, String> urlParams = queryParams(rawUrl);
            String user = firstText(text(environment, "SUPABASE_DB_USER"), urlParams.get("user"));
            String password = firstText(text(environment, "SUPABASE_DB_PASSWORD"), urlParams.get("password"));

            if (user.isEmpty()) {
                throw new IllegalStateException("Falta el usuario de Supabase: pega la cadena JDBC completa "
                        + "en SUPABASE_DB_URL o define SUPABASE_DB_USER (tiene la forma postgres.REFERENCIA). " + WHERE);
            }
            if (password.isEmpty() || PASSWORD_PLACEHOLDER.matcher(password).matches()) {
                throw new IllegalStateException("Falta la contraseña de la base de datos: escríbela en "
                        + "SUPABASE_DB_PASSWORD. Es la que elegiste al crear el proyecto de Supabase "
                        + "(se puede restablecer en Database > Settings).");
            }

            Map<String, Object> connection = new LinkedHashMap<>();
            connection.put("spring.datasource.url", withoutCredentials(rawUrl));
            connection.put("spring.datasource.username", user);
            connection.put("spring.datasource.password", password);
            environment.getPropertySources().addFirst(new MapPropertySource("supabase-connection", connection));
        };
    }

    private static String text(ConfigurableEnvironment environment, String name) {
        String value = environment.getProperty(name);
        return value == null ? "" : value.trim();
    }

    private static String firstText(String preferred, String fallback) {
        if (StringUtils.hasText(preferred)) {
            return preferred;
        }
        return fallback == null ? "" : fallback;
    }

    /** Parámetros que van después del "?" en la URL, ya decodificados. */
    private static Map<String, String> queryParams(String url) {
        Map<String, String> params = new LinkedHashMap<>();
        int start = url.indexOf('?');
        if (start < 0) {
            return params;
        }
        for (String pair : url.substring(start + 1).split("&")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                params.put(pair.substring(0, equals), URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8));
            }
        }
        return params;
    }

    /** La misma URL sin usuario ni contraseña: esos dos datos se pasan aparte. */
    private static String withoutCredentials(String url) {
        int start = url.indexOf('?');
        if (start < 0) {
            return url;
        }
        List<String> kept = new ArrayList<>();
        for (String pair : url.substring(start + 1).split("&")) {
            if (!pair.isBlank() && !pair.startsWith("user=") && !pair.startsWith("password=")) {
                kept.add(pair);
            }
        }
        String base = url.substring(0, start);
        return kept.isEmpty() ? base : base + "?" + String.join("&", kept);
    }
}
