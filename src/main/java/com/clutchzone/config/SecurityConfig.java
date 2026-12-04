package com.clutchzone.config;

import com.clutchzone.model.Usuario;
import com.clutchzone.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * Seguridad MVC (SDD-03 y SDD-06): autenticación contra JPA y acceso a rutas por rol.
 * No hay capa Service: el UserDetailsService consulta directamente el repositorio.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Carga el usuario y todos sus roles desde MySQL. Un usuario inactivo no puede entrar. */
    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return username -> {
            Usuario u = usuarioRepository.findByNombreUsuario(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
            String[] roles = u.getRoles().stream()
                    .map(r -> r.getNombreRol())
                    .toArray(String[]::new);
            return User.withUsername(u.getNombreUsuario())
                    .password(u.getPasswordHash())
                    .roles(roles)
                    .disabled(!u.isActivo())
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UsuarioRepository usuarioRepository) throws Exception {
        // Comportamiento normal tras el login (vuelve a la página pedida o a "/")
        SavedRequestAwareAuthenticationSuccessHandler exitoNormal = new SavedRequestAwareAuthenticationSuccessHandler();
        exitoNormal.setDefaultTargetUrl("/lobby");

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/bienvenida", "/login", "/registro", "/recuperar", "/restablecer",
                                 "/videojuegos", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/torneos", "/ranking", "/lobby", "/jugadores", "/jugadores/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/torneos/*/inscribirse").hasRole("JUGADOR")
                .requestMatchers("/css/**", "/js/**", "/img/**", "/webjars/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/organizador/**").hasRole("ORGANIZADOR")
                .requestMatchers("/coach/**").hasRole("COACH")
                .requestMatchers("/jugador/**").hasRole("JUGADOR")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                // SDD-24: si la cuenta debe cambiar su clave, se marca la sesión y se envía a /cambiar-clave
                .successHandler((request, response, authentication) -> {
                    boolean debeCambiar = usuarioRepository.findByNombreUsuario(authentication.getName())
                            .map(Usuario::isDebeCambiarClave).orElse(false);
                    if (debeCambiar) {
                        request.getSession().setAttribute(CambioClaveFilter.ATRIBUTO, true);
                        response.sendRedirect(request.getContextPath() + "/cambiar-clave");
                    } else {
                        exitoNormal.onAuthenticationSuccess(request, response, authentication);
                    }
                })
                .permitAll())
            // El filtro corre ya autenticado y antes de decidir la autorización
            .addFilterBefore(new CambioClaveFilter(), AuthorizationFilter.class)
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"));
        return http.build();
    }
}
