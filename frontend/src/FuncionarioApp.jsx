import { useCallback, useEffect, useState } from "react";
import { API, chamar, rotulo } from "./api.js";

const RESTAURANTE = "Sabor do Sertão";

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
              <span className={`badge ${p.status}`}>{rotulo(p.status)}</span>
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
              <span className={`badge ${p.status}`}>{rotulo(p.status)}</span>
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
                {" · "}Pedido #{e.pedidoId} (mesa {e.mesa}) → <b>{rotulo(e.status)}</b>: {e.mensagem}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  );
}

export default function FuncionarioApp() {
  const [token, setToken] = useState("");
  // O token fica só na memória: ao recarregar a página, é preciso entrar de novo
  const sair = useCallback(() => setToken(""), []);

  return (
    <>
      <header className="cabecalho">
        <h1>{RESTAURANTE} · Equipe</h1>
      </header>
      <div className="faixa" />
      <main>
        {token ? (
          <PainelFuncionario token={token} onSair={sair} />
        ) : (
          <LoginFuncionario onEntrar={setToken} />
        )}
      </main>
    </>
  );
}