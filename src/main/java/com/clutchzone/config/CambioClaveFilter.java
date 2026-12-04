package com.clutchzone.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * SDD-24: mientras la sesión tenga pendiente el cambio obligatorio de clave (cuenta de
 * administrador de arranque), cualquier ruta redirige a /cambiar-clave. Solo se permiten esa
 * pantalla, la salida de sesión, la página de error y los recursos estáticos.
 * No es un Servlet escrito a mano: es un filtro de Spring Security, se registra en SecurityConfig.
 */
public class CambioClaveFilter extends OncePerRequestFilter {

    /** Atributo de sesión que marca el cambio de clave pendiente. */
    public static final String ATRIBUTO = "DEBE_CAMBIAR_CLAVE";

    private static final String RUTA_CAMBIO = "/cambiar-clave";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (pendiente(request) && !permitida(request)) {
            response.sendRedirect(request.getContextPath() + RUTA_CAMBIO);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean pendiente(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || !Boolean.TRUE.equals(sesion.getAttribute(ATRIBUTO))) {
            return false;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }

    private boolean permitida(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return ruta.equals(RUTA_CAMBIO)
                || ruta.equals("/logout")
                || ruta.equals("/error")
                || ruta.startsWith("/css/") || ruta.startsWith("/js/")
                || ruta.startsWith("/img/") || ruta.startsWith("/webjars/");
    }
}
