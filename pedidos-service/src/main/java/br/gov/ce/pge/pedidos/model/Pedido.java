package br.gov.ce.pge.pedidos.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pedidos")
@Getter
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int mesa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPedido status;

    @Column(nullable = false)
    private Instant criadoEm;

    /** Momento da última mudança de status. A automação usa para contar o tempo de cada etapa. */
    @Column(nullable = false)
    private Instant ultimaMudanca;

        /** Controle de concorrência: se dois toques chegarem juntos, o segundo é recusado em vez de sobrescrever. */
    @Version
    private Long versao;

    /** Código aleatório que só o cliente recebe, para acompanhar o próprio pedido. */
    @Column(nullable = false, unique = true, updatable = false)
    private String codigoAcompanhamento;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ItemPedido> itens = new ArrayList<>();

    protected Pedido() {
        // exigido pelo JPA
    }

    public Pedido(int mesa) {
        this.mesa = mesa;
        this.status = StatusPedido.RECEBIDO;
        this.criadoEm = Instant.now();
        this.ultimaMudanca = this.criadoEm;
        this.codigoAcompanhamento = UUID.randomUUID().toString();
    }

    public void adicionarItem(ItemPedido item) {
        item.vincularA(this);
        itens.add(item);
    }

    /** Pedido entregue sai da fila da cozinha. */
    public boolean estaNaFila() {
        return status != StatusPedido.ENTREGUE;
    }

    /** Avança o status respeitando a ordem do ciclo de vida. */
    public void avancarPara(StatusPedido novo) {
        if (!status.podeIrPara(novo)) {
            throw new IllegalStateException("Transição inválida: " + status + " → " + novo);
        }
        this.status = novo;
        this.ultimaMudanca = Instant.now();
    }
}