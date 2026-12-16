package br.gov.ce.pge.pedidos.service;

import br.gov.ce.pge.pedidos.dto.EventoStatus;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    private final RestClient restClient = RestClient.create();
    private final String urlWebhook;
    private final String segredoWebhook;

    public NotificacaoService(@Value("${app.webhook.url}") String urlWebhook,
                              @Value("${app.webhook.secret}") String segredoWebhook) {
        this.urlWebhook = urlWebhook;
        this.segredoWebhook = segredoWebhook;
    }

    /** Envia a mudança de status ao webhook. Falhas são só registradas no log. */
    public void enviar(Long pedidoId, int mesa, StatusPedido status, String mensagem) {
        EventoStatus evento = new EventoStatus(pedidoId, mesa, status, mensagem, Instant.now());
        log.info("Pedido {} (mesa {}) -> {}: {}", pedidoId, mesa, status, mensagem);
        try {
            restClient.post()
                    .uri(urlWebhook)
                    .header("X-Webhook-Token", segredoWebhook)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(evento)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Falha ao enviar webhook do pedido {}: {}", pedidoId, e.getMessage());
        }
    }
}