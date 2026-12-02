package com.tecsup.cliente_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Pedido tal como lo devuelve pedido-service (GET /api/pedidos/cliente/{id}).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PedidoResumenDTO {
    private Long id;
    private Long productoId;
    private int cantidad;
    private String estado;
}
