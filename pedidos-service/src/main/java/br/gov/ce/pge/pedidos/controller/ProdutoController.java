package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.model.Produto;
import br.gov.ce.pge.pedidos.repository.ProdutoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoRepository produtoRepository;

    public ProdutoController(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

   
    @GetMapping
    public List<Produto> listar() {
        return produtoRepository.findByDisponivelTrueOrderByNomeAsc();
    }
}