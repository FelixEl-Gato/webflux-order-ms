package com.pe.orderms.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableMethodSecurity(prePostEnabled = false, securedEnabled = false)
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain api(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)        // <— evita 403 por CSRF en POST/PUT/DELETE
                .authorizeExchange(ex -> ex
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated()                   // <— solo autenticación, sin roles
                )
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))      // <— valida JWT
                .build();
    }
}
