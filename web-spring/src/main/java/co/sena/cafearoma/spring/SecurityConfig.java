package co.sena.cafearoma.spring;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class SecurityConfig {
    @Bean UserDetailsService users() {
        // Cuentas del entorno académico; la contraseña operativa se inyecta desde el entorno.
        String password = System.getenv().getOrDefault("APP_PASSWORD", "");
        if (password.isBlank()) { throw new IllegalStateException("Defina APP_PASSWORD para el acceso al módulo."); }
        String hash = new BCryptPasswordEncoder().encode(password);
        return new InMemoryUserDetailsManager(
                User.withUsername("admin@cafearoma.co").password("{bcrypt}" + hash).roles("ADMIN").build(),
                User.withUsername("empleado@cafearoma.co").password("{bcrypt}" + hash).roles("EMPLOYEE").build());
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth.requestMatchers("/assets/**", "/catalogo/**", "/api/v1/csrf", "/login", "/error").permitAll().anyRequest().hasRole("ADMIN"))
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                        (request, response, failure) -> response.setStatus(401),
                        request -> request.getServletPath().startsWith("/api/v1/")))
                .formLogin(login -> login.loginPage("/login").usernameParameter("email").defaultSuccessUrl("/productos", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; form-action 'self'; frame-ancestors 'none'")))
                .build();
    }
}
