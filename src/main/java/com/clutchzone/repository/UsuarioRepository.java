package com.clutchzone.repository;

import com.clutchzone.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByTokenRecuperacion(String tokenRecuperacion);

    boolean existsByNombreUsuario(String nombreUsuario);

    boolean existsByCorreo(String correo);

    /**
     * SDD-28: búsqueda pública de jugadores por nombre de usuario (coincidencia parcial, sin
     * distinguir mayúsculas). Solo usuarios activos con el rol indicado. El texto digitado entra
     * como parámetro nombrado: se trata siempre como dato y nunca altera la consulta (SDD-30).
     * El carácter '!' es el de escape de LIKE; el controlador escapa %, _ y ! antes de llamar.
     */
    @Query("SELECT DISTINCT u FROM Usuario u JOIN u.roles r "
         + "WHERE r.nombreRol = :rol AND u.activo = true "
         + "AND LOWER(u.nombreUsuario) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' "
         + "ORDER BY u.nombreUsuario")
    List<Usuario> buscarPorNombreUsuario(@Param("texto") String texto,
                                         @Param("rol") String rol,
                                         Pageable pageable);

    /** SDD-29: cantidad de usuarios por rol (un usuario con dos roles cuenta en ambos). */
    @Query("SELECT r.nombreRol, COUNT(u) FROM Usuario u JOIN u.roles r GROUP BY r.nombreRol")
    List<Object[]> contarPorRol();
}
