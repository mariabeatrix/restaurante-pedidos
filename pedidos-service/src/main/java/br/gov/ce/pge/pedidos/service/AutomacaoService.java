package br.gov.ce.pge.pedidos.service;

import br.gov.ce.pge.pedidos.model.ItemPedido;
import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import br.gov.ce.pge.pedidos.repository.PedidoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Faz os pedidos andarem sozinhos: cada etapa dura o tempo configurado (20 s por padrão). */
@Service
public class AutomacaoService {

    private final PedidoRepository pedidoRepository;
    private final NotificacaoService notificacao;
    private final Duration tempoPorEtapa;

    public AutomacaoService(PedidoRepository pedidoRepository,
                            NotificacaoService notificacao,
                            @Value("${app.automacao.tempo-por-etapa-segundos}") long segundos) {
        this.pedidoRepository = pedidoRepository;
        this.notificacao = notificacao;
        this.tempoPorEtapa = Duration.ofSeconds(segundos);
    }

    @Scheduled(fixedDelayString = "${app.automacao.intervalo-ms}")
    @Transactional
    public void avancarPedidos() {
        Instant agora = Instant.now();
        for (Pedido pedido : pedidoRepository.findByStatusNotOrderByCriadoEmAsc(StatusPedido.ENTREGUE)) {
            if (Duration.between(pedido.getUltimaMudanca(), agora).compareTo(tempoPorEtapa) < 0) {
                continue; // essa etapa ainda não terminou
            }
            switch (pedido.getStatus()) {
                case RECEBIDO -> {
                    pedido.avancarPara(StatusPedido.EM_PREPARACAO);
                    pedido.getItens().forEach(ItemPedido::iniciarPreparo);
                    notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                            "Pedido em preparo na cozinha");
                }
                case EM_PREPARACAO -> {
                    pedido.avancarPara(StatusPedido.PRONTO);
                    notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                            "Pronto! Garçom, leve o pedido à mesa " + pedido.getMesa());
                }
                case PRONTO -> {
                    pedido.avancarPara(StatusPedido.ENTREGUE);
                    notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                            "Entregue à mesa " + pedido.getMesa() + " e removido da fila");
                }
                default -> { }
            }
        }
    }
}