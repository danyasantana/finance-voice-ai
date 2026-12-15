# Contrato de API — Finance Voice AI

> Base URL: `/api/v1`
> Contrato legível por máquina: `GET /v3/api-docs` (OpenAPI 3).
> Swagger UI: `GET /swagger-ui.html`.
>
> Este documento é a referência do frontend Angular. Ele é atualizado a cada PR que
> altera o contrato. O `writing-block.md` continua sendo o guia de produto e estilo.

## Convenções

- JSON com `camelCase`.
- IDs são UUID em string.
- Dinheiro: `{ "amount": 85.50, "currency": "BRL" }`.
- Datas de transação: `transactionDate` como `YYYY-MM-DD` (`LocalDate`).
- Timestamps: ISO-8601 local, ex. `2026-12-10T14:32:00` (fuso do app: `America/Sao_Paulo`).
- Paginação (a partir do B4): envelope próprio.

```json
{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }
```

- Erro (formato atual, estável):

```json
{ "message": "Erro de validação", "details": "amount: must be positive", "timestamp": "2026-12-10T14:32:00" }
```

- Códigos: `400` validação, `404` inexistente/rota, `405` método não permitido, `409` conflito, `410` ação expirada, `500` erro interno.

## Endpoints implementados hoje

| Método | Rota | Descrição |
|---|---|---|
| POST | `/chat` | Envia mensagem; devolve `reply`, `sessionId` e `pendingAction` opcional |
| GET | `/chat/history?sessionId=` | Histórico persistido da sessão |
| POST | `/chat/actions/{actionId}/confirm` | Confirma e executa a ação pendente |
| POST | `/chat/actions/{actionId}/cancel` | Cancela a ação pendente (`204`) |
| DELETE | `/chat/{sessionId}` | Limpa a sessão (histórico, memória e pendências) |
| GET | `/categories?type=EXPENSE` | Lista categorias (filtro opcional por tipo) |
| POST | `/categories` | Cria categoria (`201`) |
| PUT | `/categories/{id}` | Renomeia categoria (`200`) |
| DELETE | `/categories/{id}` | Remove categoria (`204`; `409` se em uso) |
| GET | `/transactions` | Lista transações (array; ou página com `page`/`size`) |
| GET | `/transactions/{id}` | Busca transação por ID |
| POST | `/transactions` | Cria transação (`201`) |
| PUT | `/transactions/{id}` | Atualiza transação |
| DELETE | `/transactions/{id}` | Remove transação (`204`) |
| GET | `/dashboard/summary?month=AAAA-MM` | Resumo do dashboard (mês atual se omitido) |
| GET | `/reports/monthly?from&to` | Série mensal e totais do período |
| GET | `/reports/by-category?from&to&type` | Totais por categoria (padrão `EXPENSE`) |
| POST | `/voice/command` | Texto já transcrito; devolve resposta do chat + `sessionId` + `pendingAction` |
| POST | `/embedding/search` | Busca semântica com `TransactionResponse` + `score` |
| POST | `/moderation/check` | Moderação explícita (`categories` é array) |
| GET | `/settings/ai` | Provedor e modelos de IA ativos |
| GET | `/v3/api-docs` | OpenAPI |
| GET | `/swagger-ui.html` | Swagger UI |

### Categorias

- `type` é `INCOME` ou `EXPENSE` e **não pode ser alterado** após a criação (renomear muda só o nome).
- Nome é normalizado com `trim`, máximo de 255 caracteres.
- Duplicidade é por **nome sem diferenciar maiúsculas + tipo**: `Alimentação` e `alimentação` colidem.
- `DELETE` devolve `409` quando existe transação usando a categoria.
- Erros: `400` entrada inválida, `404` categoria inexistente, `409` duplicidade ou uso.

```json
{ "id": "uuid", "name": "Alimentação", "type": "EXPENSE" }
```

```json
{ "name": "Alimentação", "type": "EXPENSE" }
```

### Transações

- `GET /transactions` sem `page`/`size` devolve um **array** (compatível com a SPA atual). Com qualquer um dos dois, devolve o envelope paginado.
- Filtros opcionais: `from` e `to` (`AAAA-MM-DD`, por `transaction_date`), `type`, `categoryId` e `q` (busca em descrição e nome da categoria).
- `page` inicia em `0`; `size` padrão `20`, máximo `100`.
- `POST` exige `type`, `amount > 0` e uma categoria (`categoryId` **ou** `categoryName`). Quando só o nome é enviado, a categoria é criada se não existir.
- `transactionDate` é opcional; sem ela, usa a data atual.
- A categoria precisa ser do mesmo tipo da transação (`INCOME`/`EXPENSE`).
- Erros: `400` entrada inválida, `404` transação/categoria inexistente, `409` conflito de categoria.

```json
{
  "id": "uuid",
  "type": "EXPENSE",
  "money": { "amount": 85.50, "currency": "BRL" },
  "description": "Mercado",
  "categoryId": "uuid",
  "categoryName": "Alimentação",
  "transactionDate": "2026-12-05",
  "createdAt": "2026-12-05T19:10:00",
  "updatedAt": "2026-12-05T19:10:00"
}
```

```json
{
  "content": [ /* TransactionResponse */ ],
  "page": 0,
  "size": 20,
  "totalElements": 42,
  "totalPages": 3
}
```

```json
{
  "type": "EXPENSE",
  "amount": 85.50,
  "description": "Mercado",
  "categoryName": "Alimentação",
  "transactionDate": "2026-12-05"
}
```

### Dashboard

`GET /dashboard/summary?month=2026-12`

- Sem `month`, usa o mês atual. Formato inválido devolve `400`.
- `totalIncome`, `totalExpense` e `balance` são **do mês consultado** (`balance = totalIncome - totalExpense`).
- `expensesByCategory`: apenas despesas do mês, da maior para a menor. `percentage` é a participação no total de despesas do mês, com 2 casas decimais.
- `monthlyEvolution`: sempre 6 meses, terminando no mês consultado; meses sem movimento vêm zerados.
- `recentTransactions`: as 5 transações mais recentes (`transactionDate DESC, createdAt DESC`), no mesmo formato de `TransactionResponse`.
- Todos os valores são agregados em SQL (sem carregar transações em memória).

```json
{
  "month": "2026-12",
  "totalIncome": 5000.00,
  "totalExpense": 3760.00,
  "balance": 1240.00,
  "expensesByCategory": [
    { "categoryId": "uuid", "categoryName": "Alimentação", "total": 820.00, "percentage": 21.81 }
  ],
  "monthlyEvolution": [
    { "month": "2026-12", "income": 5000.00, "expense": 3760.00, "balance": 1240.00 }
  ],
  "recentTransactions": [ /* TransactionResponse */ ]
}
```

### Relatórios

`GET /reports/monthly?from=2026-01-01&to=2026-12-31`

- Sem `from`/`to`, cobre os últimos 6 meses (até hoje).
- A série vem **sem lacunas**: todo mês do intervalo aparece, zerado se não houver movimento.
- Meses nas bordas consideram apenas o intervalo pedido.
- Período máximo: **24 meses** (`400` acima disso); `from > to` devolve `400`.

```json
{
  "from": "2026-01-01",
  "to": "2026-12-31",
  "totalIncome": 5000.00,
  "totalExpense": 3760.00,
  "totalBalance": 1240.00,
  "months": [
    { "month": "2026-08", "income": 2070.00, "expense": 522.00, "balance": 1548.00 }
  ]
}
```

`GET /reports/by-category?from=2026-08-01&to=2026-08-31&type=EXPENSE`

- `type` é `INCOME` ou `EXPENSE` (padrão `EXPENSE`).
- `percentage` é a participação da categoria no total do tipo, com 2 casas.
- Ordenado do maior total para o menor.
- Mesmo período padrão de 6 meses do relatório mensal.

```json
{
  "from": "2026-08-01",
  "to": "2026-08-31",
  "type": "EXPENSE",
  "total": 522.00,
  "categories": [
    { "categoryId": "uuid", "categoryName": "Mipes", "total": 200.00, "percentage": 38.31, "transactionCount": 1 }
  ]
}
```

### Assistente com confirmação

`POST /chat`

```json
{
  "reply": "Entendi uma despesa de R$ 50,00 em Alimentação para 11/12/2026 (Almoço). Confirma o registro?",
  "response": "Entendi uma despesa de R$ 50,00 em Alimentação para 11/12/2026 (Almoço). Confirma o registro?",
  "sessionId": "default",
  "pendingActionId": "uuid",
  "pendingAction": {
    "id": "uuid",
    "type": "CREATE_TRANSACTION",
    "status": "PENDING",
    "expiresAt": "2026-12-11T01:30:00",
    "preview": {
      "type": "EXPENSE",
      "amount": 50.00,
      "currency": "BRL",
      "description": "Almoço",
      "categoryName": "Alimentação",
      "transactionDate": "2026-12-11"
    }
  }
}
```

- `pendingAction` é `null` quando a mensagem não gera operação financeira.
- A IA **nunca** persiste direto: `proposeTransaction` só cria a ação pendente.
- `response` é um **alias temporário** de `reply` para a SPA vanilla; será removido no cutover Angular.
- TTL padrão da ação: 15 minutos (`ASSISTANT_PENDING_ACTION_TTL`).

`POST /chat/actions/{actionId}/confirm` → `200`

```json
{
  "executed": { "id": "uuid", "type": "EXPENSE", "money": { "amount": 50.00, "currency": "BRL" } },
  "message": "Transação registrada com sucesso"
}
```

- Ação expirada → `410` (e status vira `EXPIRED`).
- Ação já confirmada/cancelada → `409`.
- Ação inexistente → `404`.
- Duas confirmações concorrentes executam **uma única vez** (lock pessimista + transação).

`POST /chat/actions/{actionId}/cancel` → `204`; ação expirada → `410`.

`GET /chat/history?sessionId=default` → lista de `{ id, role, content, createdAt }` em ordem cronológica.

`DELETE /chat/{sessionId}` → `204`; apaga o histórico, a memória do modelo e cancela pendências da sessão.

### Voz

`POST /voice/command` recebe `{ "text": "...", "sessionId": "opcional" }`.

- Sem `sessionId`, o backend gera um (`voice-<uuid>`).
- Devolve `{ text, sessionId, audioBase64, pendingAction }`.
- **Não há moderação implícita**: o texto vai direto ao assistente. Moderação é explícita via `/moderation/check`.
- TTS continua no navegador (Web Speech API); o endpoint stub foi removido.

### Busca semântica

`POST /embedding/search` recebe `{ "query": "...", "topK": 5 }`.

- `topK` inválido vira `5`; o máximo é `50`.
- Resposta: `[{ "transaction": TransactionResponse, "score": 0.87 }]`, ordenada por similaridade.
- Implementação atual é O(n) em memória com `nomic-embed-text`; pgvector fica para evolução futura.

### Moderação

`POST /moderation/check` recebe `{ "text": "..." }`.

```json
{ "approved": false, "reason": "spam", "categories": ["spam"] }
```

- `categories` é sempre um array (vazio quando aprovado).
- Resposta ilegível do modelo vira `approved: false` com motivo explícito.

### Configuração de IA

`GET /settings/ai` → `{ "provider": "ollama", "chatModel": "llama3.2", "embeddingModel": "nomic-embed-text" }`.

## Endpoints planejados

> Itens fora do escopo atual do backend.

### Resumo por IA

`POST /reports/ai-summary` → resumo em linguagem natural do período (reutiliza o fluxo do assistente).

## Compatibilidade

- O frontend Angular só consome este contrato; a SPA vanilla atual será removida no cutover (F10).
- Alterações incompatíveis exigem atualização deste documento e regeneração dos tipos (`openapi-typescript`).
