package br.gov.ce.pge.pedidos.config;

import br.gov.ce.pge.pedidos.model.Produto;
import br.gov.ce.pge.pedidos.repository.ProdutoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProdutoRepository produtoRepository;

    public DataInitializer(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

    @Override
    public void run(String... args) {
        if (produtoRepository.count() > 0) {
            return; // já populado
        }
        produtoRepository.saveAll(List.of(
                new Produto("Baião de Dois", Produto.Tipo.PRATO, new BigDecimal("36.50")),            // id 1
                new Produto("Carne de Sol com Macaxeira", Produto.Tipo.PRATO, new BigDecimal("52.00")),
                new Produto("Moqueca de Peixe", Produto.Tipo.PRATO, new BigDecimal("58.00")),
                new Produto("Suco de Cajá", Produto.Tipo.BEBIDA, new BigDecimal("9.00")),             // id 4
                new Produto("Caipirinha", Produto.Tipo.BEBIDA, new BigDecimal("18.00")),
                new Produto("Água de Coco", Produto.Tipo.BEBIDA, new BigDecimal("7.00"))
        ));
    }
}