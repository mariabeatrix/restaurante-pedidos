import { useEffect, useState } from "react";
import { ETAPAS, chamar, fotoDoProduto, formatarPreco, lerData } from "./api.js";

const RESTAURANTE = "Sabor do Sertão";

// Edite aqui o prato do dia e a promoção. O nome do prato precisa ser igual ao do cardápio.
const PRATO_DO_DIA = {
  nome: "Baião de Dois",
  descricao: "Arroz, feijão verde e queijo coalho, servido quentinho na hora.",
};

const PROMOCAO = {
  titulo: "Combo do dia",
  texto: "Baião de Dois + Suco de Cajá com 10% de desconto.",
};

const CHAVE_MESA = "mesa";
const CHAVE_PEDIDOS = "meusPedidos";

function lerLista(chave) {
  try {
    return JSON.parse(localStorage.getItem(chave)) || [];
  } catch {
    return [];
  }
}

/* ---------- Componentes menores ---------- */

function Foto({ nome }) {
  const [falhou, setFalhou] = useState(false);
  if (falhou) {
    return <div className="foto sem-foto">{nome}</div>;
  }
  return (
    <img
      className="foto"
      src={fotoDoProduto(nome)}
      alt={nome}
      onError={() => setFalhou(true)}
    />
  );
}

function Destaques({ produtos, onAdicionar }) {
  const prato = produtos.find((p) => p.nome === PRATO_DO_DIA.nome);

  return (
    <section className="destaques">
      <article className="cartao destaque-prato">
        <span className="selo">Prato do dia</span>
        <Foto nome={PRATO_DO_DIA.nome} />
        <h2>{PRATO_DO_DIA.nome}</h2>
        <p>{PRATO_DO_DIA.descricao}</p>
        <div className="rodape-destaque">
          <strong>{prato ? formatarPreco(prato.preco) : ""}</strong>
          {prato && (
            <button type="button" className="botao-principal" onClick={() => onAdicionar(prato)}>
              Adicionar ao pedido
            </button>
          )}
        </div>
      </article>

      <article className="cartao promocao">
        <span className="selo">Promoção</span>
        <h2>{PROMOCAO.titulo}</h2>
        <p>{PROMOCAO.texto}</p>
      </article>
    </section>
  );
}

function CardCardapio({ produto, quantidade, onMudar }) {
  return (
    <article className="prato-card">
      <Foto nome={produto.nome} />
      <div className="prato-info">
        <strong>{produto.nome}</strong>
        <small>{formatarPreco(produto.preco)}</small>
      </div>
      <div className="stepper">
        <button
          type="button"
          onClick={() => onMudar(produto.id, quantidade - 1)}
          disabled={quantidade === 0}
        >
          −
        </button>
        <span>{quantidade}</span>
        <button type="button" onClick={() => onMudar(produto.id, quantidade + 1)}>
          +
        </button>
      </div>
    </article>
  );
}

function CartaoPedido({ codigo, onOcultar }) {
  const [dados, setDados] = useState(null);
  const [erro, setErro] = useState("");
  const [agora, setAgora] = useState(Date.now());

  useEffect(() => {
    let ativo = true;

    async function atualizar() {
      try {
        const d = await chamar(`/acompanhar/${codigo}`);
        if (ativo) {
          setDados(d);
          setErro("");
        }
      } catch (e) {
        if (ativo) setErro(e.message);
      }
    }

    atualizar();
    const busca = setInterval(atualizar, 2000);
    const relogio = setInterval(() => setAgora(Date.now()), 500);
    return () => {
      ativo = false;
      clearInterval(busca);
      clearInterval(relogio);
    };
  }, [codigo]);

  if (!dados) {
    return (
      <article className="cartao pedido-cliente">
        <p>{erro || "Carregando seu pedido..."}</p>
        {erro && (
          <button type="button" className="botao-secundario" onClick={onOcultar}>
            Remover da lista
          </button>
        )}
      </article>
    );
  }

  const indice = ETAPAS.findIndex((e) => e.chave === dados.status);
  const etapaAtual = ETAPAS[indice] || ETAPAS[0];
  const entregue = dados.status === "ENTREGUE";
  const fim = lerData(dados.ultimaMudanca) + dados.segundosPorEtapa * 1000;
  const restam = Math.max(0, Math.ceil((fim - agora) / 1000));

  return (
    <article className="cartao pedido-cliente">
      <div className="cabecalho-pedido">
        <h3>Mesa {dados.mesa} · Pedido {codigo.slice(0, 6).toUpperCase()}</h3>
        {entregue && (
          <button type="button" className="link-simples" onClick={onOcultar}>
            Ocultar
          </button>
        )}
      </div>

      <ul className="etapas">
        {ETAPAS.map((etapa, i) => (
          <li key={etapa.chave} className={i < indice ? "feito" : i === indice ? "atual" : ""}>
            <span className="bolinha">{i < indice ? "✓" : i + 1}</span>
            {etapa.nome}
          </li>
        ))}
      </ul>

      <div className="status-destaque">
        <p>{etapaAtual.frase}</p>
        {!entregue && <p className="contagem">Próxima etapa em {restam}s</p>}
      </div>

      <ul className="itens-pedido">
        {dados.itens.map((item) => (
          <li key={item}>{item}</li>
        ))}
      </ul>
    </article>
  );
}

/* ---------- Site do cliente ---------- */

export default function ClienteApp() {
  const [produtos, setProdutos] = useState([]);
  const [quantidades, setQuantidades] = useState({});
  const [mesa, setMesa] = useState(() => localStorage.getItem(CHAVE_MESA) || "");
  const [codigos, setCodigos] = useState(() => lerLista(CHAVE_PEDIDOS));
  const [erro, setErro] = useState("");
  const [aviso, setAviso] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    chamar("/produtos")
      .then(setProdutos)
      .catch(() => setErro("Não foi possível carregar o cardápio. Chame um garçom."));
  }, []);

    function mudar(id, valor) {
    setErro("");
    setQuantidades((atuais) => ({ ...atuais, [id]: Math.max(0, valor) }));
  }
  
  function adicionar(produto) {
    mudar(produto.id, (quantidades[produto.id] || 0) + 1);
  }

  const itensEscolhidos = produtos.filter((p) => (quantidades[p.id] || 0) > 0);
  const total = itensEscolhidos.reduce(
    (soma, p) => soma + quantidades[p.id] * Number(p.preco),
    0
  );

  async function enviarPedido(e) {
    e.preventDefault();
    setErro("");
    setAviso("");

    const numeroMesa = Number(mesa);
    if (!Number.isInteger(numeroMesa) || numeroMesa < 1 || numeroMesa > 99) {
      setErro("Informe o número da sua mesa (de 1 a 99).");
      return;
    }
    if (itensEscolhidos.length === 0) {
      setErro("Escolha pelo menos um item.");
      return;
    }

    const itens = itensEscolhidos.map((p) => ({
      produtoId: p.id,
      quantidade: quantidades[p.id],
    }));

    setEnviando(true);
    try {
      const pedido = await chamar("/pedidos", {
        metodo: "POST",
        corpo: { mesa: numeroMesa, itens },
      });
      localStorage.setItem(CHAVE_MESA, String(numeroMesa));
      const novos = [pedido.codigoAcompanhamento, ...codigos];
      localStorage.setItem(CHAVE_PEDIDOS, JSON.stringify(novos));
      setCodigos(novos);
      setQuantidades({});
      setAviso("Pedido enviado! Acompanhe o andamento logo abaixo.");
    } catch (err) {
      setErro(err.message);
    } finally {
      setEnviando(false);
    }
  }

  function ocultar(codigo) {
    const novos = codigos.filter((c) => c !== codigo);
    localStorage.setItem(CHAVE_PEDIDOS, JSON.stringify(novos));
    setCodigos(novos);
  }

  const pratos = produtos.filter((p) => p.tipo === "PRATO");
  const bebidas = produtos.filter((p) => p.tipo === "BEBIDA");

  return (
    <>
      <header className="cabecalho">
        <h1>{RESTAURANTE}</h1>
      </header>
      <div className="faixa" />

      <main>
        <Destaques produtos={produtos} onAdicionar={adicionar} />

        {erro && <p className="erro">{erro}</p>}
        {aviso && <p className="sucesso">{aviso}</p>}

        {codigos.length > 0 && (
          <section>
            <h2 className="titulo-secao">Meus pedidos</h2>
            {codigos.map((c) => (
              <CartaoPedido key={c} codigo={c} onOcultar={() => ocultar(c)} />
            ))}
          </section>
        )}

        <section className="cartao">
          <h2>Cardápio</h2>

          <h3 className="subtitulo">Pratos</h3>
          <div className="grade">
            {pratos.map((p) => (
              <CardCardapio
                key={p.id}
                produto={p}
                quantidade={quantidades[p.id] || 0}
                onMudar={mudar}
              />
            ))}
          </div>

          <h3 className="subtitulo">Bebidas</h3>
          <div className="grade">
            {bebidas.map((p) => (
              <CardCardapio
                key={p.id}
                produto={p}
                quantidade={quantidades[p.id] || 0}
                onMudar={mudar}
              />
            ))}
          </div>
        </section>

        <section className="cartao">
          <h2>Seu pedido</h2>

          {itensEscolhidos.length === 0 ? (
            <p>Nenhum item escolhido ainda.</p>
          ) : (
            <ul className="resumo">
              {itensEscolhidos.map((p) => (
                <li key={p.id}>
                  <span>{quantidades[p.id]}x {p.nome}</span>
                  <span>{formatarPreco(quantidades[p.id] * Number(p.preco))}</span>
                </li>
              ))}
            </ul>
          )}

          <form onSubmit={enviarPedido} className="fechamento">
            <label>
              Número da sua mesa
              <input
                type="number"
                min="1"
                max="99"
                value={mesa}
                onChange={(e) => setMesa(e.target.value)}
              />
            </label>

            <div className="rodape-pedido">
              <strong>Total: {formatarPreco(total)}</strong>
              <button type="submit" className="botao-principal" disabled={enviando}>
                {enviando ? "Enviando..." : "Enviar pedido"}
              </button>
            </div>
          </form>
        </section>
      </main>
    </>
  );
}