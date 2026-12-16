package br.gov.ce.pge.pedidos.dto;

import java.util.List;


public record PedidoMensagem(Long pedidoId, int mesa, List<Item> itens) {

    public record Item(Long produtoId, String nome, int quantidade) {}
}