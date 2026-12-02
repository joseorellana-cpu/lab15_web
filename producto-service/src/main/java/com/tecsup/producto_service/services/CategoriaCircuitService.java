package com.tecsup.producto_service.services;

import com.tecsup.producto_service.client.CategoriaClient;
import com.tecsup.producto_service.dto.CategoriaDTO;
import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Consulta a categoria-service protegida con Resilience4j.
 * Orden de ejecucion: Retry( CircuitBreaker( Bulkhead( llamada Feign ) ) ).
 * El fallback va solo en @Retry (el mas externo): si estuviera tambien en el
 * Circuit Breaker, este devolveria el fallback y el Retry nunca reintentaria.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoriaCircuitService {

    private final CategoriaClient categoriaClient;

    @Retry(name = "categoriaRetry", fallbackMethod = "categoriaFallback")
    @CircuitBreaker(name = "categoriaService")
    @Bulkhead(name = "categoriaBulkhead")
    public CategoriaDTO obtenerCategoria(Long id) {
        log.info("Llamando a categoria-service... (categoria {})", id);
        return categoriaClient.obtenerCategoria(id);
    }

    // 404: la categoria fue eliminada; no es una falla del servicio
    public CategoriaDTO categoriaFallback(Long id, FeignException.NotFound ex) {
        log.warn("Categoria {} no encontrada en categoria-service", id);
        return null;
    }

    // Servicio caido, lento, circuito abierto o bulkhead lleno
    public CategoriaDTO categoriaFallback(Long id, Exception ex) {
        log.warn("Fallback ejecutado - Circuit Breaker activado: {}", ex.getMessage());
        return new CategoriaDTO(id, "Categoría temporal no disponible", null);
    }
}
