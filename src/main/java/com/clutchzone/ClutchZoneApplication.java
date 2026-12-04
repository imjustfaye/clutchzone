package com.clutchzone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Punto de entrada de ClutchZone.
 * Al extender SpringBootServletInitializer (clase propia de Spring), la aplicación arranca dentro de
 * un Tomcat externo cuando se despliega como WAR (SDD-21), sin escribir ningún Servlet ni web.xml.
 * El método main sigue sirviendo para ejecutarla desde el IDE.
 */
@SpringBootApplication
public class ClutchZoneApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(ClutchZoneApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(ClutchZoneApplication.class, args);
    }
}
