package br.gov.ce.pge.pedidos.dto;

import br.gov.ce.pge.pedidos.model.StatusPedido;

import java.time.Instant;


public record EventoStatus(
        Long pedidoId,
        int mesa,
        StatusPedido status,
        String mensagem,
        Instant ocorridoEm) {
}