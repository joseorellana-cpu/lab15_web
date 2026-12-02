package com.tecsup.categoria_service.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Muestra los valores que llegaron desde el Config Server.
 * GET /api/categorias/config
 */
@RestController
@RequestMapping("/api/categorias/config")
public class ConfigController {

    @Value("${spring.application.name}")
    private String servicio;

    @Value("${empresa.ambiente:sin configurar}")
    private String ambiente;

    @Value("${mensaje.texto:Config Server no disponible}")
    private String mensaje;

    @Value("${server.port:8080}")
    private String puerto;

    @GetMapping
    public Map<String, String> configuracion() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("servicio", servicio);
        datos.put("ambiente", ambiente);
        datos.put("puerto", puerto);
        datos.put("mensaje", mensaje);
        return datos;
    }
}
