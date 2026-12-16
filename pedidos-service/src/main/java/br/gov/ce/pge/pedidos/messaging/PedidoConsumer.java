package br.gov.ce.pge.pedidos.messaging;

import br.gov.ce.pge.pedidos.dto.PedidoMensagem;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import br.gov.ce.pge.pedidos.service.NotificacaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;


@Component
public class PedidoConsumer {

    private static final Logger log = LoggerFactory.getLogger(PedidoConsumer.class);

    private final NotificacaoService notificacao;

    public PedidoConsumer(NotificacaoService notificacao) {
        this.notificacao = notificacao;
    }

    @RabbitListener(queues = "${app.fila.pedidos}")
    public void notificarCozinha(PedidoMensagem mensagem) {
        String resumo = mensagem.itens().stream()
                .map(i -> i.quantidade() + "x " + i.nome())
                .collect(Collectors.joining(", "));

        log.info("Novo pedido da fila: mesa {} -> {}", mensagem.mesa(), resumo);
        notificacao.enviar(mensagem.pedidoId(), mensagem.mesa(), StatusPedido.RECEBIDO,
                "Cozinha notificada: " + resumo);
    }
}