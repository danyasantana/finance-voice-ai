# Finance Voice AI

API inteligente de orçamento financeiro com Spring Boot e Spring AI

Assistente de IA que interpreta comandos de texto e voz para gerenciar suas finanças —
propor receitas/despesas (com confirmação explícita), consultar saldos e obter relatórios
mensais. Utiliza Ollama (LLMs 100% locais) com custo zero em APIs externas, sem tokens ou
assinaturas pagas.

![Finance Voice AI — Dashboard Angular](docs/screenshots/finance-voice-ai-1-dashboard-desktop-dark.png)

## 📋 Visão Geral

Sistema de orçamento pessoal single-user (sem login, porém exposto apenas em `127.0.0.1` por padrão). O frontend é Angular 22 e a voz usa Web Speech API do navegador (gratuita, no cliente). Nenhuma escrita financeira feita pela IA é persistida sem confirmação do usuário.

## 🚀 Funcionalidades de IA

| Feature | Status | Descrição |
|---------|--------|-----------|
| **Chat Completion (Spring AI + Ollama)** | ✅ | Conversa com IA local (`llama3.2`) e confirmação explícita antes de gravar operações |
| **Embedding (Spring AI + Ollama)** | ✅ | Busca semântica de transações com `nomic-embed-text` |
| **Text to Image** | ⏳ | Geração de imagens (fase futura) |
| **Transcrição de áudio (voz)** | ✅ | Captura/transcrição no navegador via Web Speech API (cliente) |
| **Síntese de voz** | ✅ | Leitura de respostas no navegador via Web Speech API (cliente) |
| **Moderação** | ✅ | Moderação explícita sob demanda (não filtra chat/voz automaticamente) |

## 🛠 Stack Tecnológica

- **Backend:** Java 21, Spring Boot 3.4.13, Spring AI 1.0.0, Spring Data JPA (Hibernate)
- **Database:** PostgreSQL 16
- **AI Provider:** Ollama (100% gratuito e local: `llama3.2` e `nomic-embed-text`)
- **Frontend:** Angular 22 (standalone, signals, zoneless), Node.js 24
- **Arquitetura:** DDD + Clean Architecture + SOLID

> **Suporte do Spring Boot:** usamos `3.4.13` (último patch da linha 3.4.x), mas a linha
> Spring Boot 3.4.x está fora do suporte OSS — não recebe mais correções de segurança
> gratuitas. A migração para Spring Boot 4.1 está planejada em PR separado.

## 📁 Estrutura do Projeto

```
src/main/java/com/finance/voice/
├── FinanceVoiceApplication.java
├── domain/
│   ├── shared/
│   │   ├── Money.java
│   │   ├── Currency.java
│   │   ├── CategoryId.java
│   │   └── TransactionId.java
│   ├── category/
│   │   ├── Category.java
│   │   └── CategoryRepository.java
│   └── transaction/
│       ├── Transaction.java
│       ├── TransactionType.java
│       └── TransactionRepository.java
├── application/
│   ├── category/CategoryService.java
│   ├── transaction/
│   │   ├── TransactionService.java
│   │   ├── TransactionCommand.java
│   │   └── TransactionView.java
│   └── exception/ (NotFoundException, ConflictException, ...)
├── infrastructure/
│   ├── ai/
│   │   ├── ChatService.java
│   │   ├── OllamaEmbeddingAdapter.java
│   │   ├── OllamaModerationAdapter.java
│   │   └── tools/FinancialTools.java
│   ├── config/
│   │   ├── AiConfig.java
│   │   └── CorsConfig.java
│   └── persistence/
│       ├── jpa/ (adaptadores, entidades e repositórios JPA — padrão)
│       └── Jdbc*Repository.java (consultas SQL diretas de dashboard, relatórios, histórico e ações pendentes)
└── interfaces/
    └── rest/
        ├── CategoryController.java
        ├── ChatController.java
        ├── TransactionController.java
        ├── VoiceController.java
        ├── EmbeddingController.java
        ├── ModerationController.java
        ├── GlobalExceptionHandler.java
        └── dto/
```

O frontend Angular fica em `frontend/` e roda em paralelo na porta `4200`. O Dockerfile empacota o build Angular dentro do jar; para rodar localmente sem Docker, use `./mvnw spring-boot:run` (API) + `npm start` no `frontend/`.

## 🏃 Como Executar

### Pré-requisitos
- Java 21 (para rodar o backend fora do Docker)
- Node.js 24 LTS (para rodar o Angular fora do Docker)
- Docker e Docker Compose (plugin `docker compose`)
- Todos os binds publicados pelo `docker-compose.yml` ficam restritos a `127.0.0.1`.

### Opção A — Tudo no Docker (abre a interface Angular já empacotada)
```bash
docker compose up -d --build
```

Acesse **http://localhost:8080** — o container faz o build do Angular, copia o bundle
para dentro do jar e o Spring Boot serve a SPA (com fallback de rotas) e a API na mesma porta.

- PostgreSQL: `127.0.0.1:5432`
- Ollama: `127.0.0.1:11434`
- App: `127.0.0.1:8080` (dentro do container o Spring escuta em `0.0.0.0` via `SERVER_ADDRESS=0.0.0.0`, sem expor fora da máquina por causa do bind do Compose)

Para parar: `docker compose down` (adicione `-v` apenas se quiser apagar os volumes de dados/modelos).

### Opção B — Desenvolvimento local (backend e frontend separados)
1. Suba apenas a infraestrutura:
   ```bash
   docker compose up -d postgres ollama
   ```
   > **Porta 5432 ocupada:** se você tem PostgreSQL local (ex.: Homebrew), pare-o antes
   > (`brew services stop postgresql@14`) ou confira com `lsof -nP -iTCP:5432 -sTCP:LISTEN`.

2. Baixe os modelos no Ollama (se estiver usando o Ollama da sua máquina, sem container):
   ```bash
   ollama pull llama3.2
   ollama pull nomic-embed-text
   ```
   No Compose, o Spring AI também baixa modelos ausentes automaticamente (`pull-model-strategy: when_missing`).

3. Backend (API em `http://127.0.0.1:8080`):
   ```bash
   ./mvnw spring-boot:run
   ```
   Por segurança no modo local (single-user, sem login), `server.address` usa `127.0.0.1` por padrão (`SERVER_ADDRESS`). Não é recomendado expor em `0.0.0.0`.

4. Frontend Angular em outro terminal:
   ```bash
   cd frontend
   npm ci
   npm start
   ```
   Acesse **http://localhost:4200** (ou `http://127.0.0.1:4200`) — o dev server faz proxy de `/api` e `/actuator` para `127.0.0.1:8080`.

> **Por que `http://localhost:8080` pode não abrir a tela no modo local?**
> O repositório não versiona mais uma SPA em `src/main/resources/static/`. Quem empacota
> o Angular no jar é o `Dockerfile` (ou uma cópia manual de `frontend/dist/finance-voice-web/browser/`
> para `target/classes/static/` antes de rodar). Para desenvolvimento local, abra `http://localhost:4200`.

Variáveis de ambiente (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `OLLAMA_BASE_URL`, `SERVER_PORT`,
`SERVER_ADDRESS`, `CORS_ALLOWED_ORIGINS`) podem sobrescrever os padrões — veja [`.env.example`](.env.example)
e nunca versione o `.env` real.

## 📡 API Endpoints

### Chat
- `POST /api/v1/chat` - Envia mensagem para IA (com `pendingAction` quando houver operação)
- `GET /api/v1/chat/history?sessionId=` - Histórico da sessão
- `POST /api/v1/chat/actions/{actionId}/confirm` - Confirma e executa a ação pendente
- `POST /api/v1/chat/actions/{actionId}/cancel` - Cancela a ação pendente
- `DELETE /api/v1/chat/{sessionId}` - Limpa a sessão

### Categorias
- `GET /api/v1/categories?type=EXPENSE` - Lista categorias
- `POST /api/v1/categories` - Cria categoria
- `PUT /api/v1/categories/{id}` - Renomeia categoria
- `DELETE /api/v1/categories/{id}` - Remove categoria (409 se estiver em uso)

### Transactions
- `GET /api/v1/transactions` - Lista transações (array; com `page`/`size` devolve página)
- `GET /api/v1/transactions?from&to&type&categoryId&q` - Lista com filtros
- `GET /api/v1/transactions/{id}` - Busca transação por ID
- `POST /api/v1/transactions` - Cria transação (201; `categoryId` ou `categoryName`)
- `PUT /api/v1/transactions/{id}` - Atualiza transação
- `DELETE /api/v1/transactions/{id}` - Remove transação (204)
- `GET /api/v1/dashboard/summary?month=AAAA-MM` - Resumo do dashboard (mês atual se omitido)
- `GET /api/v1/reports/monthly?from&to` - Série mensal e totais do período
- `GET /api/v1/reports/by-category?from&to&type` - Totais por categoria (padrão `EXPENSE`)

### Voice
- `POST /api/v1/voice/command` - Comando de voz (texto transcrito); devolve `sessionId` e `pendingAction`

### Embedding
- `POST /api/v1/embedding/search` - Busca semântica (`transaction` + `score`)

### Moderation
- `POST /api/v1/moderation/check` - Moderação explícita sob demanda (`categories` como array). **Não é chamada automaticamente** pelo chat nem pela voz; o texto enviado a esses fluxos segue direto ao modelo.

### Settings
- `GET /api/v1/settings/ai` - Provedor e modelos de IA ativos

### Contrato
- OpenAPI: `http://localhost:8080/v3/api-docs`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Detalhes e endpoints planejados: [`docs/api.md`](docs/api.md)
- Stack, licenças e custos (tudo gratuito): [`docs/stack-and-costs.md`](docs/stack-and-costs.md)

## 🗄️ Banco de Dados

O schema é versionado com Flyway em `src/main/resources/db/migration`. Em bancos
já existentes, o Flyway aplica `baseline-on-migrate` (versão 1) e preserva os dados;
em bancos novos, o `V1__baseline.sql` cria schema e categorias iniciais.

A persistência de escrita usa Spring Data JPA/Hibernate com `ddl-auto: validate`: o
Flyway é a fonte da verdade do schema. Consultas analíticas/leitura (dashboard,
relatórios, histórico e ações pendentes) usam `JdbcTemplate` diretamente.

## 🧪 Testes e CI

- **Backend (JUnit/Mockito, `./mvnw verify`):** 205 testes.
- **Frontend (Vitest, `npm run test:ci`):** 41 testes em 10 arquivos.

```bash
./mvnw verify

cd frontend
npm run lint
npm run test:ci
npm run build
```

O projeto inclui GitHub Actions gratuita (`.github/workflows/ci.yml`) com jobs separados
para backend (`./mvnw -B verify`) e frontend (Node 24: `npm ci`, lint, testes e build)
em pushes para `main` e pull requests.

## 📚 Arquitetura

### DDD (Domain-Driven Design)
- **Domain:** Entidades, Value Objects, Repositories (portas)
- **Infrastructure:** Implementações (AI, Persistence)
- **Interfaces:** Controllers e DTOs

### Clean Architecture
- Dependências apontam para dentro
- Domain não depende de infraestrutura
- Testes unitários isolados

## 🔧 Tool Calling (FinancialTools)

Ferramentas registradas para a IA (somente leitura/proposta; nenhuma persiste diretamente):

1. `proposeTransaction` - Propõe receita/despesa (gera ação pendente; só executa após confirmação explícita do usuário via `/api/v1/chat/actions/{id}/confirm`)
2. `checkBalance` - Consulta saldo
3. `listTransactions` - Lista por período
4. `getMonthlySummary` - Resumo mensal

## 📝 Licença

MIT
