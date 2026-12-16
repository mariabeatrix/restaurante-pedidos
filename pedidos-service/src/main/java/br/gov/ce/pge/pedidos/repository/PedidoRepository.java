package br.gov.ce.pge.pedidos.repository;

import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    /** Busca os pedidos abertos já com itens e produtos, em uma única consulta. */
    @Query("SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.itens i LEFT JOIN FETCH i.produto " +
           "WHERE p.status <> :status ORDER BY p.criadoEm ASC")
    List<Pedido> findByStatusNotOrderByCriadoEmAsc(@Param("status") StatusPedido status);

    Optional<Pedido> findByCodigoAcompanhamento(String codigo);
}