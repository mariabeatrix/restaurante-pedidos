# Pedidos do Restaurante: Teste Prático PGE-CE

Microserviço de pedidos com Spring Boot, PostgreSQL, RabbitMQ, webhook de status e painel em React. O cliente faz o pedido pela mesa, e a equipe acompanha e atende pelo painel protegido por login.

## Pré-requisitos

- Docker Desktop em execução
- Git (para clonar o projeto)

## Como rodar

1. Clone o repositório e entre na pasta:

   ```bash
   git clone https://github.com/SEU_USUARIO/restaurante-pedidos.git
   cd restaurante-pedidos
   ```

2. Crie o arquivo `.env` na raiz, copiando o modelo:

   ```bash
   cp .env.example .env
   ```

   O `.env` guarda as credenciais da equipe e o segredo do webhook. Ele não vai para o Git.

3. Suba tudo com um único comando:

   ```bash
   docker compose up --build -d
   ```

4. Acesse:
   - Painel: http://localhost:3000
   - API: http://localhost:8080/produtos
   - RabbitMQ: http://localhost:15672 (usuário `guest`, senha `guest`)
   - PostgreSQL (para o pgAdmin): servidor `localhost`, porta `5433`, banco `restaurante`, usuário e senha `restaurante`

Para parar, rode `docker compose down`. Para apagar também os dados do banco, rode `docker compose down -v`.

## Como usar

- **Cliente:** escolha "Sou cliente", informe o número da mesa, monte o pedido e acompanhe. O status muda sozinho a cada 20 segundos: Na fila, Em preparo, Pronto e Entregue.
- **Equipe:** escolha "Sou funcionário" e entre com o número e a senha definidos no `.env`. No painel, a cozinha marca os itens em preparo e avisa quando o pedido está pronto, e o garçom confirma a entrega. Os botões funcionam junto com a automação, e o pedido sai da fila ao ser entregue.

## Testes unitários

```bash
cd pedidos-service && mvn test
```

Ou, sem Maven instalado, pela raiz do projeto:

```bash
docker run --rm -v "$PWD/pedidos-service":/app -w /app maven:3.9-eclipse-temurin-17 mvn test
```

Os testes cobrem a criação de pedido com publicação na fila e a regra que impede marcar como pronto um pedido que não está em preparo.

## Endpoints

| Método | Caminho | Acesso | Descrição |
|---|---|---|---|
| GET | /produtos | público | Lista o cardápio |
| POST | /pedidos | público | Registra o pedido da mesa e devolve o código de acompanhamento |
| GET | /acompanhar/{codigo} | público | Status do pedido, usando o código secreto |
| POST | /auth/funcionario | público | Login da equipe, devolve um token |
| GET | /pedidos/fila | equipe | Pedidos ainda não entregues |
| POST | /cozinha/pedidos/{id}/itens/{itemId}/preparando | equipe | Item em preparo |
| POST | /cozinha/pedidos/{id}/pronto | equipe | Pedido pronto, notifica o garçom |
| POST | /garcom/pedidos/{id}/entregue | equipe | Pedido entregue, sai da fila |
| POST | /webhook/status | segredo | Recebe as mudanças de status |
| GET | /webhook/historico | equipe | Histórico de mudanças |
| GET | /webhook/eventos | equipe | Canal em tempo real (SSE) |

A equipe envia o token no cabeçalho `Authorization: Bearer <token>`. O webhook exige o cabeçalho `X-Webhook-Token`, com o valor de `WEBHOOK_SECRET`.

## Decisões de arquitetura

- **Fila:** cada pedido é gravado no PostgreSQL e publicado na fila `pedidos.novos` do RabbitMQ. Um listener consome a mensagem e notifica a cozinha.
- **Automação:** um agendador roda a cada 2 segundos e avança cada pedido após 20 segundos em cada etapa.
- **Remoção da fila:** ao ser entregue, o pedido deixa de aparecer em `/pedidos/fila`.
- **Webhook e tempo real:** cada mudança de status é enviada ao webhook, que repassa o evento ao painel por Server-Sent Events.
- **Segurança:** a senha da equipe é guardada só como hash BCrypt. Após 5 tentativas erradas, o login fica bloqueado por 1 minuto. O token vale por 8 horas. Os pedidos têm limites de mesa, itens e quantidade. Pedidos concorrentes no mesmo registro são controlados por versão, para que um toque não sobrescreva o outro. O acompanhamento do cliente usa um código aleatório que só ele recebe.

## Limitações conhecidas

- O histórico do webhook fica em memória e some ao reiniciar o serviço.
- O token da equipe vai na URL do canal em tempo real, o que é aceitável para teste, mas não para produção.
- Não há HTTPS. Em produção, o correto seria um proxy reverso na frente da API.
- A API deve rodar em uma única instância, porque o agendador e o canal em tempo real guardam estado na memória.
- O padrão Transactional Outbox não foi implementado, então um pedido salvo com RabbitMQ fora do ar não seria publicado depois.