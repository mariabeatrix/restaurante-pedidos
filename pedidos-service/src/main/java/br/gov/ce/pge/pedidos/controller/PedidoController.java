package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.dto.NovoPedidoRequest;
import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

   
    @PostMapping
    public ResponseEntity<Pedido> criar(@Valid @RequestBody NovoPedidoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.criar(req));
    }

    
    @GetMapping("/fila")
    public List<Pedido> fila() {
        return pedidoService.listarFila();
    }
}