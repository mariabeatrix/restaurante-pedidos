package br.gov.ce.pge.pedidos.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "produtos")
@Getter
public class Produto {

    public enum Tipo { PRATO, BEBIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false)
    private boolean disponivel = true;

    protected Produto() {
        
    }

    public Produto(String nome, Tipo tipo, BigDecimal preco) {
        this.nome = nome;
        this.tipo = tipo;
        this.preco = preco;
    }
}