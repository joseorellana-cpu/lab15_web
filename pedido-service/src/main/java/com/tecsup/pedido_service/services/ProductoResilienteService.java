package com.tecsup.pedido_service.services;

import com.tecsup.pedido_service.client.ProductoClient;
import com.tecsup.pedido_service.dto.ProductoDTO;
import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Consulta al producto con Bulkhead Pattern (+ Circuit Breaker).
 * Solo 2 llamadas simultaneas a producto-service; las demas esperan como maximo
 * 1 s y luego reciben el fallback, asi un servicio lento no agota los hilos de pedido-service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductoResilienteService {

    private final ProductoClient productoClient;

    @CircuitBreaker(name = "productoService", fallbackMethod = "productoFallback")
    @Bulkhead(name = "productoBulkhead")
    public ProductoDTO obtenerProducto(Long id) {
        log.info("Llamando a producto-service... (producto {})", id);
        return productoClient.obtenerProducto(id);
    }

    // 404: el producto ya no existe
    public ProductoDTO productoFallback(Long id, FeignException.NotFound ex) {
        log.warn("Producto {} ya no existe en producto-service", id);
        return null;
    }

    public ProductoDTO productoFallback(Long id, Exception ex) {
        log.warn("Fallback ejecutado (producto {}): {}", id, ex.getMessage());
        return new ProductoDTO(id, "Producto temporal no disponible", null);
    }
}
