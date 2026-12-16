package br.gov.ce.pge.pedidos.repository;

import br.gov.ce.pge.pedidos.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByDisponivelTrueOrderByNomeAsc();
}