package br.gov.ce.pge.pedidos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Número da mesa + lista de produtos, com limites para evitar pedidos absurdos. */
public record NovoPedidoRequest(
        @Min(1) @Max(99) int mesa,
        @NotEmpty @Size(max = 20) List<@Valid ItemRequest> itens) {

    public record ItemRequest(@NotNull Long produtoId, @Min(1) @Max(20) int quantidade) {}
}