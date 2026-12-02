package com.tecsup.cliente_service.services;

import com.tecsup.cliente_service.client.PedidoClient;
import com.tecsup.cliente_service.dto.PedidoResumenDTO;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Consulta a pedido-service protegida con Circuit Breaker.
 * Si pedido-service esta caido se devuelve null (sin pedidos) en lugar de fallar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PedidoCircuitService {

    private final PedidoClient pedidoClient;

    @CircuitBreaker(name = "pedidoService", fallbackMethod = "pedidosFallback")
    public List<PedidoResumenDTO> pedidosDelCliente(Long clienteId) {
        log.info("Llamando a pedido-service... (cliente {})", clienteId);
        return pedidoClient.pedidosPorCliente(clienteId);
    }

    public List<PedidoResumenDTO> pedidosFallback(Long clienteId, Exception ex) {
        log.warn("Circuit Breaker activado: {}", ex.getMessage());
        return null;
    }
}
