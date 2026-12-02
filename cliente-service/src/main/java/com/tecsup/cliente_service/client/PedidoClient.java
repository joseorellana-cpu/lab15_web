package com.tecsup.cliente_service.client;

import com.tecsup.cliente_service.dto.PedidoResumenDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Cliente Feign de pedido-service (resuelto por nombre en Eureka).
 */
@FeignClient(name = "pedido-service")
public interface PedidoClient {

    @GetMapping("/api/pedidos/cliente/{clienteId}")
    List<PedidoResumenDTO> pedidosPorCliente(@PathVariable("clienteId") Long clienteId);
}
