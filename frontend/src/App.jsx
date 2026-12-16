import { useCallback, useEffect, useState } from "react";

const API = `http://${window.location.hostname}:8080`;
const RESTAURANTE = "Sabor do Sertão";

// Chamada à API. O erro guarda o status HTTP para a tela decidir o que fazer.
async function chamar(caminho, { metodo = "GET", corpo, token } = {}) {
  const cabecalhos = {};
  if (corpo) cabecalhos["Content-Type"] = "application/json";
  if (token) cabecalhos["Authorization"] = `Bearer ${token}`;

  const res = await fetch(API + caminho, {
    method: metodo,
    headers: cabecalhos,
    body: corpo ? JSON.stringify(corpo) : undefined,
  });

  if (!res.ok) {
    const dados = await res.json().catch(() => ({}));
    const erro = new Error(dados.erro || mensagemPadrao(res.status));
    erro.status = res.status;
    throw erro;
  }
  return res.json();
}

function mensagemPadrao(status) {
  if (status === 401) return "Sessão inválida. Entre novamente.";
  if (status === 429) return "Muitas tentativas. Aguarde um minuto.";
  if (status === 409) return "Essa ação não é permitida agora.";
  return "Algo deu errado. Tente de novo.";
}

// O Java envia datas com mais casas decimais do que o JavaScript aceita
function lerData(iso) {
  return new Date(iso.replace(/(\.\d{3})\d+/, "$1")).getTime();
}

function formatarPreco(valor) {
  return Number(valor).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

const ETAPAS = [
  { chave: "RECEBIDO", nome: "Na fila", frase: "Seu pedido chegou e aguarda a cozinha." },
  { chave: "EM_PREPARACAO", nome: "Em preparo", frase: "A cozinha está preparando seu pedido." },
  { chave: "PRONTO", nome: "Pronto", frase: "Seu pedido está pronto e indo para a sua mesa." },
  { chave: "ENTREGUE", nome: "Entregue", frase: "Bom apetite! Seu pedido foi entregue." },
];

function rotulo(status) {
  return ETAPAS.find((e) => e.chave === status)?.nome || status;
}

/* ---------- Tela inicial ---------- */

function TelaInicial({ onCliente, onFuncionario }) {
  return (
    <section className="inicio">
      <p className="boas-vindas">Bem-vindo! Como você quer entrar?</p>
      <div className="escolhas">
        <button className="escolha cliente" onClick={onCliente}>Sou cliente</button>
        <button className="escolha equipe" onClick={onFuncionario}>Sou funcionário</button>
      </div>
    </section>
  );
}

/* ---------- Cliente ---------- */

function EntradaMesa({ onConfirmar }) {
  const [valor, setValor] = useState("");
  const [erro, setErro] = useState("");

  function confirmar(e) {
    e.preventDefault();
    const numero = Number(valor);
    if (!Number.isInteger(numero) || numero < 1 || numero > 99) {
      setErro("Digite um código de mesa entre 1 e 99.");
      return;
    }
    onConfirmar(numero);
  }

  return (
    <section className="cartao estreito">
      <h2>Qual é a sua mesa?</h2>
      <form onSubmit={confirmar} className="formulario">
        <input
          className="campo-grande"
          type="number"
          min="1"
          max="99"
          placeholder="Código da mesa"
          value={valor}
          onChange={(e) => setValor(e.target.value)}
        />
        {erro && <p className="erro">{erro}</p>}
        <button type="submit" className="botao-principal">Ver cardápio</button>
      </form>
    </section>
  );
}

function Cardapio({ mesa, onEnviado }) {
  const [produtos, setProdutos] = useState([]);
  const [quantidades, setQuantidades] = useState({});
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    chamar("/produtos").then(setProdutos).catch((e) => setErro(e.message));
  }, []);

  const total = produtos.reduce(
    (soma, p) => soma + (quantidades[p.id] || 0) * Number(p.preco),
    0
  );

  function mudar(id, valor) {
    setQuantidades((atuais) => ({ ...atuais, [id]: Math.max(0, Number(valor) || 0) }));
  }

  async function enviar(e) {
    e.preventDefault();
    const itens = Object.entries(quantidades)
      .filter(([, qtd]) => qtd > 0)
      .map(([id, qtd]) => ({ produtoId: Number(id), quantidade: qtd }));

    if (itens.length === 0) {
      setErro("Escolha pelo menos um item.");
      return;
    }

    setErro("");
    setEnviando(true);
    try {
      const pedido = await chamar("/pedidos", { metodo: "POST", corpo: { mesa, itens } });
      onEnviado(pedido.codigoAcompanhamento);
    } catch (err) {
      setErro(err.message);
      setEnviando(false);
    }
  }

  const pratos = produtos.filter((p) => p.tipo === "PRATO");
  const bebidas = produtos.filter((p) => p.tipo === "BEBIDA");

  function linha(p) {
    return (
      <div key={p.id} className="item">
        <div>
          <strong>{p.nome}</strong>
          <small>{formatarPreco(p.preco)}</small>
        </div>
        <input
          type="number"
          min="0"
          placeholder="0"
          value={quantidades[p.id] || ""}
          onChange={(e) => mudar(p.id, e.target.value)}
        />
      </div>
    );
  }

  return (
    <section className="cartao">
      <h2>Mesa {mesa} · Cardápio</h2>
      <form onSubmit={enviar}>
        <div className="colunas-cardapio">
          <div>
            <h3>🍛 Pratos</h3>
            {pratos.map(linha)}
          </div>
          <div>
            <h3>🥤 Bebidas</h3>
            {bebidas.map(linha)}
          </div>
        </div>
        {erro && <p className="erro">{erro}</p>}
        <div className="rodape-pedido">
          <strong>Total: {formatarPreco(total)}</strong>
          <button type="submit" className="botao-principal" disabled={enviando}>
            {enviando ? "Enviando..." : "Fazer pedido"}
          </button>
        </div>
      </form>
    </section>
  );
}

function Acompanhamento({ codigo, onNovoPedido }) {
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

  if (!dados && erro) {
    return (
      <section className="cartao estreito">
        <p className="erro">{erro}</p>
        <button className="botao-principal" onClick={onNovoPedido}>Fazer novo pedido</button>
      </section>
    );
  }
  if (!dados) {
    return (
      <section className="cartao estreito">
        <p>Carregando seu pedido...</p>
      </section>
    );
  }

  const indice = ETAPAS.findIndex((e) => e.chave === dados.status);
  const entregue = dados.status === "ENTREGUE";
  const fimEtapa = lerData(dados.ultimaMudanca) + dados.segundosPorEtapa * 1000;
  const restam = Math.max(0, Math.ceil((fimEtapa - agora) / 1000));

  return (
    <section className="cartao">
      <h2>Mesa {dados.mesa} · Seu pedido</h2>

      <ul className="etapas">
        {ETAPAS.map((etapa, i) => (
          <li
            key={etapa.chave}
            className={i < indice ? "feito" : i === indice ? "atual" : ""}
          >
            <span className="bolinha">{i < indice ? "✓" : i + 1}</span>
            {etapa.nome}
          </li>
        ))}
      </ul>

      <div className="status-destaque">
        <p>{ETAPAS[indice].frase}</p>
        {!entregue && <p className="contagem">Próxima etapa em {restam}s</p>}
      </div>

      <h3>Seus itens</h3>
      <ul>
        {dados.itens.map((item) => <li key={item}>{item}</li>)}
      </ul>

      {entregue && (
        <button className="botao-principal" onClick={onNovoPedido}>Fazer novo pedido</button>
      )}
    </section>
  );
}

/* ---------- Funcionário ---------- */

function LoginFuncionario({ onEntrar }) {
  const [numero, setNumero] = useState("");
  const [senha, setSenha] = useState("");
  const [erro, setErro] = useState("");
  const [entrando, setEntrando] = useState(false);

  async function entrar(e) {
    e.preventDefault();
    setErro("");
    setEntrando(true);
    try {
      const { token } = await chamar("/auth/funcionario", {
        metodo: "POST",
        corpo: { numero, senha },
      });
      onEntrar(token);
    } catch (err) {
      setErro(err.status === 401 ? "Número ou senha incorretos." : err.message);
      setEntrando(false);
    }
  }

  return (
    <section className="cartao estreito">
      <h2>Área da equipe</h2>
      <form onSubmit={entrar} className="formulario">
        <label>
          NÚM. FUNCIONÁRIO
          <input
            type="text"
            inputMode="numeric"
            autoComplete="username"
            value={numero}
            onChange={(e) => setNumero(e.target.value)}
            required
          />
        </label>
        <label>
          SENHA
          <input
            type="password"
            autoComplete="current-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            required
          />
        </label>
        {erro && <p className="erro">{erro}</p>}
        <button type="submit" className="botao-principal" disabled={entrando}>
          {entrando ? "Entrando..." : "Entrar"}
        </button>
      </form>
    </section>
  );
}

function PainelFuncionario({ token, onSair }) {
  const [pedidos, setPedidos] = useState([]);
  const [eventos, setEventos] = useState([]);
  const [erro, setErro] = useState("");

  const carregarFila = useCallback(async () => {
    try {
      setPedidos(await chamar("/pedidos/fila", { token }));
    } catch (e) {
      if (e.status === 401) onSair();
      else setErro(e.message);
    }
  }, [token, onSair]);

  useEffect(() => {
    carregarFila();
    // O canal em tempo real recebe o token pela URL, porque o EventSource não aceita cabeçalhos
    const canal = new EventSource(`${API}/webhook/eventos?token=${encodeURIComponent(token)}`);
    canal.addEventListener("status", (msg) => {
      const evento = JSON.parse(msg.data);
      setEventos((atuais) => [evento, ...atuais].slice(0, 50));
      carregarFila();
    });
    return () => canal.close();
  }, [token, carregarFila]);

  async function executar(caminho) {
    setErro("");
    try {
      await chamar(caminho, { metodo: "POST", token });
      await carregarFila();
    } catch (e) {
      if (e.status === 401) onSair();
      else setErro(e.message);
    }
  }

  const naCozinha = pedidos.filter((p) => p.status !== "PRONTO");
  const prontos = pedidos.filter((p) => p.status === "PRONTO");

  return (
    <section>
      <div className="barra-painel">
        <h2>Painel da equipe</h2>
        <button className="botao-secundario" onClick={onSair}>Sair</button>
      </div>

      {erro && <p className="erro">{erro}</p>}

      <div className="colunas">
        <div className="coluna">
          <h3>Cozinha</h3>
          {naCozinha.length === 0 && <p>Nenhum pedido na fila.</p>}
          {naCozinha.map((p) => (
            <article key={p.id} className="pedido">
              <h4>Mesa {p.mesa} · Pedido #{p.id}</h4>
              <span className={`badge ${p.status}`}>{p.status}</span>
              <ul>
                {p.itens.map((item) => (
                  <li key={item.id}>
                    {item.quantidade}x {item.produto.nome}{" "}
                    {item.emPreparo ? (
                      <em>(em preparo)</em>
                    ) : (
                      <button
                        onClick={() =>
                          executar(`/cozinha/pedidos/${p.id}/itens/${item.id}/preparando`)
                        }
                      >
                        Em preparação
                      </button>
                    )}
                  </li>
                ))}
              </ul>
              <button
                disabled={p.status !== "EM_PREPARACAO"}
                onClick={() => executar(`/cozinha/pedidos/${p.id}/pronto`)}
              >
                Pronto → avisar garçom
              </button>
            </article>
          ))}
        </div>

        <div className="coluna">
          <h3>Garçom</h3>
          {prontos.length === 0 && <p>Nenhum pedido pronto para entrega.</p>}
          {prontos.map((p) => (
            <article key={p.id} className="pedido">
              <h4>Mesa {p.mesa} · Pedido #{p.id}</h4>
              <span className={`badge ${p.status}`}>{p.status}</span>
              <p>{p.itens.map((i) => `${i.quantidade}x ${i.produto.nome}`).join(", ")}</p>
              <button onClick={() => executar(`/garcom/pedidos/${p.id}/entregue`)}>
                Entregue à mesa
              </button>
            </article>
          ))}
        </div>

        <div className="coluna">
          <h3>Mudanças de status</h3>
          <ul className="log">
            {eventos.map((e, i) => (
              <li key={i}>
                <strong>{new Date(e.ocorridoEm).toLocaleTimeString("pt-BR")}</strong>
                {" · "}Pedido #{e.pedidoId} (mesa {e.mesa}) → <b>{e.status}</b>: {e.mensagem}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  );
}

/* ---------- Aplicação ---------- */

export default function App() {
  const [tela, setTela] = useState("inicio");
  const [mesa, setMesa] = useState(null);
  const [codigoPedido, setCodigoPedido] = useState(
    () => sessionStorage.getItem("codigoPedido") || ""
  );
  // O token da equipe fica só na memória: ao recarregar a página, é preciso entrar de novo
  const [token, setToken] = useState("");

  const sairDaEquipe = useCallback(() => {
    setToken("");
    setTela("inicio");
  }, []);

  function irParaCliente() {
    setTela(codigoPedido ? "cliente-acompanhar" : "cliente-mesa");
  }

  function pedidoEnviado(codigo) {
    sessionStorage.setItem("codigoPedido", codigo);
    setCodigoPedido(codigo);
    setTela("cliente-acompanhar");
  }

  function novoPedido() {
    sessionStorage.removeItem("codigoPedido");
    setCodigoPedido("");
    setMesa(null);
    setTela("cliente-mesa");
  }

  const mostrarInicio = tela.startsWith("cliente") || tela === "funcionario-login";

  return (
    <div>
      <header className="cabecalho">
        <h1>🌵 {RESTAURANTE}</h1>
        {mostrarInicio && (
          <button className="link" onClick={() => setTela("inicio")}>Início</button>
        )}
      </header>
      <div className="faixa" />

      <main>
        {tela === "inicio" && (
          <TelaInicial onCliente={irParaCliente} onFuncionario={() => setTela("funcionario-login")} />
        )}
        {tela === "cliente-mesa" && (
          <EntradaMesa
            onConfirmar={(n) => {
              setMesa(n);
              setTela("cliente-cardapio");
            }}
          />
        )}
        {tela === "cliente-cardapio" && <Cardapio mesa={mesa} onEnviado={pedidoEnviado} />}
        {tela === "cliente-acompanhar" && (
          <Acompanhamento codigo={codigoPedido} onNovoPedido={novoPedido} />
        )}
        {tela === "funcionario-login" && (
          <LoginFuncionario
            onEntrar={(t) => {
              setToken(t);
              setTela("funcionario-painel");
            }}
          />
        )}
        {tela === "funcionario-painel" && (
          <PainelFuncionario token={token} onSair={sairDaEquipe} />
        )}
      </main>
    </div>
  );
}