package com.tecsup.pedido_service.services;

import com.tecsup.pedido_service.client.ClienteClient;
import com.tecsup.pedido_service.dto.ClienteDTO;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Consulta al cliente con Retry Pattern (+ Circuit Breaker).
 * Si cliente-service tarda o falla, se reintenta hasta 3 veces (cada 2 s)
 * antes de devolver el fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClienteResilienteService {

    private final ClienteClient clienteClient;

    @Retry(name = "clienteRetry", fallbackMethod = "clienteFallback")
    @CircuitBreaker(name = "clienteService")
    public ClienteDTO obtenerCliente(Long id) {
        log.info("Llamando a cliente-service... (cliente {})", id);
        return clienteClient.obtenerCliente(id);
    }

    // 404: el cliente ya no existe
    public ClienteDTO clienteFallback(Long id, FeignException.NotFound ex) {
        log.warn("Cliente {} ya no existe en cliente-service", id);
        return null;
    }

    public ClienteDTO clienteFallback(Long id, Exception ex) {
        log.warn("Fallback ejecutado (cliente {}): {}", id, ex.getMessage());
        return new ClienteDTO(id, "Cliente temporal no disponible", null);
    }
}
