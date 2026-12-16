package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import br.gov.ce.pge.pedidos.repository.PedidoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

/** Acompanhamento público do pedido, usando apenas o código secreto dele. */
@RestController
@RequestMapping("/acompanhar")
public class AcompanhamentoController {

    private final PedidoRepository pedidoRepository;
    private final long segundosPorEtapa;

    public AcompanhamentoController(PedidoRepository pedidoRepository,
                                    @Value("${app.automacao.tempo-por-etapa-segundos}") long segundosPorEtapa) {
        this.pedidoRepository = pedidoRepository;
        this.segundosPorEtapa = segundosPorEtapa;
    }

    @GetMapping("/{codigo}")
    public Acompanhamento acompanhar(@PathVariable String codigo) {
        Pedido pedido = pedidoRepository.findByCodigoAcompanhamento(codigo)
                .orElseThrow(() -> new NoSuchElementException("Pedido não encontrado"));
        List<String> itens = pedido.getItens().stream()
                .map(i -> i.getQuantidade() + "x " + i.getProduto().getNome())
                .toList();
        return new Acompanhamento(pedido.getMesa(), pedido.getStatus(), itens,
                pedido.getUltimaMudanca(), segundosPorEtapa);
    }

    public record Acompanhamento(int mesa, StatusPedido status, List<String> itens,
                                 Instant ultimaMudanca, long segundosPorEtapa) {}
}