package com.tecsup.cliente_service.controller;

import com.tecsup.cliente_service.dto.ClientePedidosDTO;
import com.tecsup.cliente_service.dto.PedidoResumenDTO;
import com.tecsup.cliente_service.model.Cliente;
import com.tecsup.cliente_service.services.ClienteService;
import com.tecsup.cliente_service.services.PedidoCircuitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API REST de clientes: /api/clientes
 */
@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;
    private final PedidoCircuitService pedidoCircuitService;

    // POST /api/clientes -> 201 Created (registrar)
    @PostMapping
    public ResponseEntity<Cliente> registrar(@Valid @RequestBody Cliente cliente) {
        Cliente creado = clienteService.registrar(cliente);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.getId()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    // GET /api/clientes -> 200 OK (listar)
    @GetMapping
    public ResponseEntity<List<Cliente>> listar() {
        return ResponseEntity.ok(clienteService.listar());
    }

    // Demora simulada (ms) que llega del Config Server (perfil "demora")
    @Value("${simulacion.demora-ms:0}")
    private long demoraMs;

    // GET /api/clientes/{id} -> 200 OK / 404 (consultar por código)
    @GetMapping("/{id}")
    public ResponseEntity<Cliente> obtener(@PathVariable Long id) throws InterruptedException {
        if (demoraMs > 0) {
            // Simula un servicio lento para probar Retry / Bulkhead / Circuit Breaker
            Thread.sleep(demoraMs);
        }
        return ResponseEntity.ok(clienteService.obtener(id));
    }

    // GET /api/clientes/{id}/pedidos -> cliente + sus pedidos (consulta a pedido-service con Circuit Breaker)
    @GetMapping("/{id}/pedidos")
    public ResponseEntity<ClientePedidosDTO> pedidos(@PathVariable Long id) {
        Cliente cliente = clienteService.obtener(id);
        List<PedidoResumenDTO> pedidos = pedidoCircuitService.pedidosDelCliente(id);
        if (pedidos == null) {
            return ResponseEntity.ok(new ClientePedidosDTO(cliente, List.of(), false,
                    "pedido-service no disponible: Circuit Breaker activado"));
        }
        return ResponseEntity.ok(new ClientePedidosDTO(cliente, pedidos, true, "OK"));
    }

    // PUT /api/clientes/{id} -> 200 OK / 404 (actualizar)
    @PutMapping("/{id}")
    public ResponseEntity<Cliente> actualizar(@PathVariable Long id, @Valid @RequestBody Cliente cliente) {
        return ResponseEntity.ok(clienteService.actualizar(id, cliente));
    }

    // DELETE /api/clientes/{id} -> 204 No Content / 404 (eliminar)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        clienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
