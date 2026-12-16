package br.gov.ce.pge.pedidos.model;


public enum StatusPedido {
    RECEBIDO,
    EM_PREPARACAO,
    PRONTO,
    ENTREGUE;

    public boolean podeIrPara(StatusPedido proximo) {
        return switch (this) {
            case RECEBIDO -> proximo == EM_PREPARACAO;
            case EM_PREPARACAO -> proximo == PRONTO;
            case PRONTO -> proximo == ENTREGUE;
            case ENTREGUE -> false;
        };
    }
}