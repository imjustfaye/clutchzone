package com.clutchzone.config;

import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Profiles;

/**
 * SDD-22: en producción (perfil "prod") la aplicación lee de variables de entorno la conexión a
 * MySQL, el correo y su dirección pública. Si falta alguna, se detiene el arranque con un mensaje
 * que nombra TODAS las que faltan, en lugar de fallar más tarde con un error difícil de entender.
 * En desarrollo (perfil "dev") no valida nada: allí hay valores por defecto.
 * Se registra en META-INF/spring.factories.
 */
public class ValidadorVariablesEntorno implements EnvironmentPostProcessor {

    private static final List<String> OBLIGATORIAS = List.of(
            "MYSQL_ADDON_HOST", "MYSQL_ADDON_PORT", "MYSQL_ADDON_DB",
            "MYSQL_ADDON_USER", "MYSQL_ADDON_PASSWORD",
            "MAIL_HOST", "MAIL_PORT", "MAIL_USER", "MAIL_PASSWORD",
            "APP_BASE_URL");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment entorno, SpringApplication aplicacion) {
        if (!entorno.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }
        List<String> faltan = OBLIGATORIAS.stream()
                .filter(nombre -> {
                    String valor = entorno.getProperty(nombre);
                    return valor == null || valor.isBlank();
                })
                .toList();
        if (!faltan.isEmpty()) {
            throw new IllegalStateException("No se puede iniciar ClutchZone: falta(n) la(s) variable(s) de "
                    + "entorno " + String.join(", ", faltan) + ". Defínelas en la plataforma y vuelve a desplegar.");
        }
    }
}
