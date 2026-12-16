package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.service.PedidoService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OperacoesController {

    private final PedidoService pedidoService;

    public OperacoesController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

   
    @PostMapping("/cozinha/pedidos/{pedidoId}/itens/{itemId}/preparando")
    public Pedido itemEmPreparo(@PathVariable Long pedidoId, @PathVariable Long itemId) {
        return pedidoService.marcarItemEmPreparo(pedidoId, itemId);
    }

  
    @PostMapping("/cozinha/pedidos/{pedidoId}/pronto")
    public Pedido prontoParaEntrega(@PathVariable Long pedidoId) {
        return pedidoService.marcarProntoParaEntrega(pedidoId);
    }

    
    @PostMapping("/garcom/pedidos/{pedidoId}/entregue")
    public Pedido entregue(@PathVariable Long pedidoId) {
        return pedidoService.marcarEntregue(pedidoId);
    }
}