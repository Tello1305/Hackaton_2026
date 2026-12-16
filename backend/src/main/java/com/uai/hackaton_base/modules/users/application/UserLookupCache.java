package com.uai.hackaton_base.modules.users.application;

import com.uai.hackaton_base.modules.users.domain.User;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Recuerda durante unos segundos a quién pertenece cada sesión.
 * Cada petición necesita saber quién la hace; sin esto, todas empiezan con una consulta a la base de datos
 * solo para eso. Con la base en la nube, esa consulta de más se nota en cada pantalla.
 *
 * Cuando una cuenta cambia (rol, estado, contraseña, borrado) se olvida al momento con forget(),
 * así que quitar un acceso sigue teniendo efecto inmediato. El plazo corto es solo una segunda red.
 */
@Component
public class UserLookupCache {

    private record Entry(User user, Instant expiresAt) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Duration timeToLive;

    public UserLookupCache(@Value("${app.security.user-cache-seconds:30}") long seconds) {
        this.timeToLive = Duration.ofSeconds(Math.max(0, seconds));
    }

    /** Devuelve la cuenta recordada o, si no la hay o ya venció, la busca con "loader" y la recuerda. */
    public Optional<User> get(String email, Function<String, Optional<User>> loader) {
        if (timeToLive.isZero()) {
            return loader.apply(email);
        }
        String key = keyOf(email);
        Entry entry = entries.get(key);
        if (entry != null && entry.expiresAt().isAfter(Instant.now())) {
            return Optional.of(entry.user());
        }
        Optional<User> loaded = loader.apply(email);
        if (loaded.isPresent()) {
            entries.put(key, new Entry(loaded.get(), Instant.now().plus(timeToLive)));
        } else {
            entries.remove(key);
        }
        return loaded;
    }

    /** Olvida una cuenta: la próxima petición vuelve a leerla de la base de datos. */
    public void forget(String email) {
        if (email != null) {
            entries.remove(keyOf(email));
        }
    }

    private static String keyOf(String email) {
        return email.trim().toLowerCase();
    }
}
