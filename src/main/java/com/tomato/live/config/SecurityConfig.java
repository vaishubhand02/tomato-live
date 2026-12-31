package com.tomato.live.config;

// Import statements
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

// Configuration annotation
@Configuration
public class SecurityConfig {

    // Security Filter Chain
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            // Disable CSRF
            .csrf(csrf -> csrf.disable())

            // API Authorization Rules
            .authorizeHttpRequests(auth -> auth

                .requestMatchers("/actuator/**").permitAll()
                .requestMatchers("/docs", "/docs/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                
                .requestMatchers("/api/payments/webhook").permitAll()
                .requestMatchers("/api/eval/actors").permitAll()
                .requestMatchers(
                	    "/swagger-ui/**",
                	    "/swagger-ui.html",
                	    "/v3/api-docs/**"
                	).permitAll()

                	.requestMatchers("/", "/error").permitAll()

                	.anyRequest().authenticated()
                
            )

            // Stateless Session
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // JWT Authentication
            .oauth2ResourceServer(oauth2 ->
            oauth2.jwt(jwt ->
                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())
            )
        );

        return http.build();
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean
    public org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter jwtAuthenticationConverter() {

        var converter = new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");

            return java.util.List.of(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            "ROLE_" + role
                    )
            );
        });

        return converter;
    }
}
