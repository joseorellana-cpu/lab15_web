package com.tecsup.cliente_service.dto;

import com.tecsup.cliente_service.model.Cliente;

import java.util.List;

/**
 * Respuesta de GET /api/clientes/{id}/pedidos.
 * "pedidosDisponibles" es false cuando pedido-service fallo y actuo el fallback.
 */
public record ClientePedidosDTO(Cliente cliente, List<PedidoResumenDTO> pedidos,
                                boolean pedidosDisponibles, String mensaje) {
}
