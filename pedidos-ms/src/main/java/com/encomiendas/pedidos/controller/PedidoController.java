package com.encomiendas.pedidos.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.encomiendas.pedidos.dto.PedidoDto;
import com.encomiendas.pedidos.model.Pedido;
import com.encomiendas.pedidos.service.PedidoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<PedidoDto.Respuesta> crear(@Valid @RequestBody PedidoDto.Crear datos) {
        PedidoDto.Respuesta creado = pedidoService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    // GET /api/v1/pedidos            → todos
    // GET /api/v1/pedidos?estado=X   → filtrados por estado
    @GetMapping
    public List<PedidoDto.Respuesta> listar(@RequestParam(required = false) Pedido.Estado estado) {
        return pedidoService.listar(estado);
    }

    @GetMapping("/{id}")
    public PedidoDto.Respuesta buscarPorId(@PathVariable Long id) {
        return pedidoService.buscarPorId(id);
    }

    @GetMapping("/seguimiento/{codigo}")
    public PedidoDto.Respuesta seguimiento(@PathVariable String codigo) {
        return pedidoService.buscarPorCodigo(codigo);
    }

    @GetMapping("/{id}/historial")
    public List<PedidoDto.HistorialRespuesta> historial(@PathVariable Long id) {
        return pedidoService.historial(id);
    }

    @PutMapping("/{id}")
    public PedidoDto.Respuesta actualizar(@PathVariable Long id,
                                          @Valid @RequestBody PedidoDto.Actualizar datos) {
        return pedidoService.actualizar(id, datos);
    }

    @PatchMapping("/{id}/estado")
    public PedidoDto.Respuesta cambiarEstado(@PathVariable Long id,
                                             @Valid @RequestBody PedidoDto.CambioEstado datos) {
        return pedidoService.cambiarEstado(id, datos);
    }

    @PatchMapping("/{id}/calificacion")
    public PedidoDto.Respuesta calificar(@PathVariable Long id,
                                         @Valid @RequestBody PedidoDto.Calificacion datos) {
        return pedidoService.calificar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        pedidoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
