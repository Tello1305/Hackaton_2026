package com.uai.hackaton_base.modules.auth.infrastructure;

import com.uai.hackaton_base.modules.users.application.UserLookupCache;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserLookupCache userLookupCache;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Se recuerda unos segundos: así cada petición no empieza con una consulta solo para saber quién la hace
        return userLookupCache.get(email, userRepository::findByEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));
    }
}
