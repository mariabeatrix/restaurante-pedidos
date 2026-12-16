package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.dto.EventoStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final List<EventoStatus> historico = new CopyOnWriteArrayList<>();
    private final List<SseEmitter> ouvintes = new CopyOnWriteArrayList<>();

    
    @PostMapping("/status")
    public ResponseEntity<Void> receberStatus(@RequestBody EventoStatus evento) {
        historico.add(evento);
        log.info("Webhook: pedido {} -> {}", evento.pedidoId(), evento.status());
        transmitir(evento);
        return ResponseEntity.accepted().build();
    }

    
    @GetMapping("/historico")
    public List<EventoStatus> historico() {
        return List.copyOf(historico);
    }

    
    @GetMapping(value = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos() {
        SseEmitter emitter = new SseEmitter(0L); // 0 = sem timeout
        ouvintes.add(emitter);
        emitter.onCompletion(() -> ouvintes.remove(emitter));
        emitter.onTimeout(() -> ouvintes.remove(emitter));
        emitter.onError(e -> ouvintes.remove(emitter));
        return emitter;
    }

    private void transmitir(EventoStatus evento) {
        for (SseEmitter emitter : ouvintes) {
            try {
                emitter.send(SseEmitter.event().name("status").data(evento));
            } catch (IOException e) {
                ouvintes.remove(emitter);
            }
        }
    }
}