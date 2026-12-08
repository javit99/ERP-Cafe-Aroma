package co.sena.cafearoma.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/assets/**", "/catalogo/**", "/api/v1/csrf", "/login", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/api/v1/sesion", "/api/v1/inventario",
                                "/api/v1/inventario/movimientos", "/api/v1/inicio").hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/ventas", "/api/v1/ventas/opciones")
                                .hasAnyRole("ADMIN", "EMPLOYEE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/ventas").hasAnyRole("ADMIN", "EMPLOYEE")
                        .anyRequest().hasRole("ADMIN"))
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                        (request, response, failure) -> response.setStatus(401),
                        request -> request.getServletPath().startsWith("/api/v1/")))
                .formLogin(login -> login.loginPage("/login").usernameParameter("email")
                        .successHandler((request, response, authentication) -> {
                            boolean admin = AuthorityUtils.authorityListToSet(authentication.getAuthorities())
                                    .contains("ROLE_ADMIN");
                            response.sendRedirect(admin ? "/productos" : "/catalogo/index.html");
                        }).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; "
                        + "form-action 'self'; frame-ancestors 'none'")))
                .build();
    }
}
