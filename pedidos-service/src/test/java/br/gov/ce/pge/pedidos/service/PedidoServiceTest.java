package br.gov.ce.pge.pedidos.service;

import br.gov.ce.pge.pedidos.dto.NovoPedidoRequest;
import br.gov.ce.pge.pedidos.dto.PedidoMensagem;
import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.model.Produto;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import br.gov.ce.pge.pedidos.repository.PedidoRepository;
import br.gov.ce.pge.pedidos.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock private PedidoRepository pedidoRepository;
    @Mock private ProdutoRepository produtoRepository;
    @Mock private RabbitTemplate rabbitTemplate;
    @Mock private NotificacaoService notificacao;

    private PedidoService service;

    @BeforeEach
    void setUp() {
        service = new PedidoService(pedidoRepository, produtoRepository,
                rabbitTemplate, notificacao, "pedidos.novos");
    }

    
    @Test
    void criarPedidoSalvaEPublicaNaFila() {
        Produto baiao = new Produto("Baião de Dois", Produto.Tipo.PRATO, new BigDecimal("36.50"));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(baiao));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        NovoPedidoRequest req = new NovoPedidoRequest(5,
                List.of(new NovoPedidoRequest.ItemRequest(1L, 2)));

        Pedido salvo = service.criar(req);

        assertEquals(5, salvo.getMesa());
        assertEquals(StatusPedido.RECEBIDO, salvo.getStatus());
        assertEquals(1, salvo.getItens().size());
        verify(pedidoRepository).save(any(Pedido.class));
        verify(rabbitTemplate).convertAndSend(eq("pedidos.novos"), any(PedidoMensagem.class));
    }

   
    @Test
    void naoMarcaProntoSeAindaNaoEstaEmPreparo() {
        Pedido pedido = new Pedido(3);
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        assertThrows(IllegalStateException.class, () -> service.marcarProntoParaEntrega(10L));

        assertEquals(StatusPedido.RECEBIDO, pedido.getStatus());
        verifyNoInteractions(notificacao); 
    }
}