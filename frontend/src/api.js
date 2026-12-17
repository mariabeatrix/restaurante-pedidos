// Endereço da API: usa o mesmo computador pelo qual o site foi aberto (localhost ou IP da rede)
export const API = `http://${window.location.hostname}:8080`;

export const ETAPAS = [
  { chave: "RECEBIDO", nome: "Na fila", frase: "Seu pedido chegou e aguarda a cozinha." },
  { chave: "EM_PREPARACAO", nome: "Em preparo", frase: "A cozinha está preparando seu pedido." },
  { chave: "PRONTO", nome: "Pronto", frase: "Seu pedido está pronto e indo para a sua mesa." },
  { chave: "ENTREGUE", nome: "Entregue", frase: "Bom apetite! Seu pedido foi entregue." },
];

export function rotulo(status) {
  return ETAPAS.find((e) => e.chave === status)?.nome || status;
}

export async function chamar(caminho, { metodo = "GET", corpo, token } = {}) {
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
  if (status === 404) return "Pedido não encontrado.";
  if (status === 429) return "Muitas tentativas. Aguarde um minuto.";
  if (status === 409) return "Essa ação não é permitida agora.";
  return "Algo deu errado. Tente de novo.";
}

// O Java envia datas com mais casas decimais do que o JavaScript aceita
export function lerData(iso) {
  return new Date(iso.replace(/(\.\d{3})\d+/, "$1")).getTime();
}

export function formatarPreco(valor) {
  return Number(valor).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

// "Baião de Dois" -> "baiao-de-dois.jpg"
export function fotoDoProduto(nome) {
  const slug = nome
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/\s+/g, "-");
  return `/fotos/${slug}.jpg`;
}