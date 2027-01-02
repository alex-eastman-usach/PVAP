package com.example.demo.config;

import com.example.demo.service.CuentasService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, CuentasService cuentas) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/csrf", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/servicios/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/contratos/mis-contratos").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/contratos", "/api/contratos/agenda").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/api/contratos").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.POST, "/api/contratos/*/solicitar-cancelacion").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/contratos/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.POST, "/api/contratos/*/cierre", "/api/contratos/*/resolver-cancelacion").hasRole("ADMINISTRADOR")
                .requestMatchers("/api/contratos/**", "/api/auth/me", "/api/auth/logout").authenticated()
                .anyRequest().denyAll())
            .formLogin(form -> form.loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .successHandler((request, response, authentication) -> {
                    cuentas.registrarExito(authentication.getName());
                    response.setStatus(204);
                })
                .failureHandler((request, response, exception) -> {
                    cuentas.registrarFallo(request.getParameter("email"));
                    error(response, 401, "Credenciales incorrectas o cuenta no disponible");
                }))
            .logout(logout -> logout.logoutUrl("/api/auth/logout")
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, ex) -> error(response, 401, "Inicia sesión"))
                .accessDeniedHandler((request, response, ex) -> error(response, 403, "Acceso no autorizado o sesión expirada")))
            .requestCache(cache -> cache.disable());
        return http.build();
    }

    private static void error(HttpServletResponse response, int status, String mensaje) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
