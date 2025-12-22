package com.flightapp.apigateway.security;

import static com.flightapp.apigateway.security.RoleConstants.ADMIN;
import static com.flightapp.apigateway.security.RoleConstants.USER;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    private final JwtAuthFilter jwtFilter;

    public GatewaySecurityConfig(JwtAuthFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {

        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)

            .authorizeExchange(exchanges -> exchanges

                // ===== PUBLIC ENDPOINTS =====
                .pathMatchers(
                    "/auth/**",          // 🔥 FIXED
                    "/actuator/**",
                    "/eureka/**"
                ).permitAll()

                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // ===== PROTECTED APIs =====
                .pathMatchers("/api/admin/**").hasRole(ADMIN)
                .pathMatchers("/api/**").hasAnyRole(ADMIN, USER)

                .anyExchange().authenticated()
            )

            .addFilterAt(jwtFilter, SecurityWebFiltersOrder.AUTHENTICATION)
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .build();
    }

}
