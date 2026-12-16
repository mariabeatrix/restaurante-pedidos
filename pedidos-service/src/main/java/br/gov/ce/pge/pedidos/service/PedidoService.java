package br.gov.ce.pge.pedidos.service;

import br.gov.ce.pge.pedidos.dto.NovoPedidoRequest;
import br.gov.ce.pge.pedidos.dto.PedidoMensagem;
import br.gov.ce.pge.pedidos.model.ItemPedido;
import br.gov.ce.pge.pedidos.model.Pedido;
import br.gov.ce.pge.pedidos.model.Produto;
import br.gov.ce.pge.pedidos.model.StatusPedido;
import br.gov.ce.pge.pedidos.repository.PedidoRepository;
import br.gov.ce.pge.pedidos.repository.ProdutoRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProdutoRepository produtoRepository;
    private final RabbitTemplate rabbitTemplate;
    private final NotificacaoService notificacao;
    private final String nomeFila;

    public PedidoService(PedidoRepository pedidoRepository,
                         ProdutoRepository produtoRepository,
                         RabbitTemplate rabbitTemplate,
                         NotificacaoService notificacao,
                         @Value("${app.fila.pedidos}") String nomeFila) {
        this.pedidoRepository = pedidoRepository;
        this.produtoRepository = produtoRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.notificacao = notificacao;
        this.nomeFila = nomeFila;
    }

    
    public Pedido criar(NovoPedidoRequest req) {
        Pedido pedido = new Pedido(req.mesa());

        for (NovoPedidoRequest.ItemRequest item : req.itens()) {
            Produto produto = produtoRepository.findById(item.produtoId())
                    .orElseThrow(() -> new NoSuchElementException("Produto " + item.produtoId() + " não encontrado"));
            if (!produto.isDisponivel()) {
                throw new IllegalArgumentException("Produto '" + produto.getNome() + "' está indisponível");
            }
            pedido.adicionarItem(new ItemPedido(produto, item.quantidade()));
        }

        Pedido salvo = pedidoRepository.save(pedido);
        
        rabbitTemplate.convertAndSend(nomeFila, paraMensagem(salvo));
        return salvo;
    }

   
    public List<Pedido> listarFila() {
        return pedidoRepository.findByStatusNotOrderByCriadoEmAsc(StatusPedido.ENTREGUE);
    }

   
    @Transactional
    public Pedido marcarItemEmPreparo(Long pedidoId, Long itemId) {
        Pedido pedido = buscarNaFila(pedidoId);
        ItemPedido item = pedido.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        "Item " + itemId + " não pertence ao pedido " + pedidoId));

        item.iniciarPreparo();
        if (pedido.getStatus() == StatusPedido.RECEBIDO) {
            pedido.avancarPara(StatusPedido.EM_PREPARACAO);
        }
        notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                "Preparando: " + item.getProduto().getNome());
        return pedido;
    }

    
    @Transactional
    public Pedido marcarProntoParaEntrega(Long pedidoId) {
        Pedido pedido = buscarNaFila(pedidoId);
        pedido.avancarPara(StatusPedido.PRONTO);
        notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                "Pronto! Garçom, leve o pedido à mesa " + pedido.getMesa());
        return pedido;
    }

    
    @Transactional
    public Pedido marcarEntregue(Long pedidoId) {
        Pedido pedido = buscarNaFila(pedidoId);
        pedido.avancarPara(StatusPedido.ENTREGUE);
        notificacao.enviar(pedido.getId(), pedido.getMesa(), pedido.getStatus(),
                "Entregue à mesa " + pedido.getMesa() + " e removido da fila");
        return pedido;
    }

    private Pedido buscarNaFila(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new NoSuchElementException("Pedido " + pedidoId + " não encontrado"));
        if (!pedido.estaNaFila()) {
            throw new IllegalStateException("Pedido " + pedidoId + " já foi entregue");
        }
        return pedido;
    }

    private PedidoMensagem paraMensagem(Pedido pedido) {
        List<PedidoMensagem.Item> itens = pedido.getItens().stream()
                .map(i -> new PedidoMensagem.Item(
                        i.getProduto().getId(), i.getProduto().getNome(), i.getQuantidade()))
                .toList();
        return new PedidoMensagem(pedido.getId(), pedido.getMesa(), itens);
    }
}