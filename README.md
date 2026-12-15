# Finance Voice AI

API inteligente de orçamento financeiro com Spring Boot e Spring AI

Assistente de IA que interpreta comandos de voz para gerenciar suas finanças —
registrar despesas, consultar saldos e obter relatórios mensais, tudo por conversa.
Utiliza Ollama (LLMs 100% locais) com custo zero em APIs externas.

## 📋 Visão Geral

Sistema completo de orçamento financeiro que interpreta comandos de voz, transforma áudio em texto, executa funções reais e gera respostas áudio. Utiliza 100% de providers gratuitos (Ollama local).

## 🚀 Funcionalidades Spring AI

| Feature | Status | Descrição |
|---------|--------|-----------|
| **Chat Completion** | ✅ | Conversa com IA usando Ollama (llama3.2) e confirmação de operações |
| **Embedding** | ✅ | Busca semântica de transações |
| **Text to Image** | ⏳ | Geração de imagens (fase futura) |
| **Audio Transcription** | ✅ | Transcrição via Web Speech API |
| **Text to Speech** | ✅ | Síntese via Web Speech API |
| **Moderation** | ✅ | Filtragem de conteúdo ofensivo |

## 🛠 Stack Tecnológica

- **Backend:** Java 21, Spring Boot 3.4.1, Spring AI 1.0.0, Spring Data JPA (Hibernate)
- **Database:** PostgreSQL 16
- **AI Provider:** Ollama (100% gratuito e local)
- **Frontend:** Vanilla HTML/CSS/JavaScript (atual) + Angular 22 (migração em andamento)
- **Arquitetura:** DDD + Clean Architecture + SOLID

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
│       ├── JdbcCategoryRepository.java (legado/rollback)
│       └── JdbcTransactionRepository.java (legado/rollback)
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

O frontend Angular fica em `frontend/` e roda em paralelo na porta `4200`. A SPA
vanilla atual continua em `src/main/resources/static/` até o cutover da F10.

## 🏃 Como Executar

### Pré-requisitos
- Java 21
- Docker e Docker Compose
- Ollama instalado

### 1. Iniciar Infraestrutura
```bash
docker-compose up -d
```

> **Porta 5432 ocupada:** o projeto usa `localhost:5432` por padrão. Se você tem um
> PostgreSQL local (por exemplo, Homebrew `postgresql@14`), pare-o antes de subir o container:
>
> ```bash
> brew services stop postgresql@14
> ```
>
> Para conferir quem está escutando na porta: `lsof -nP -iTCP:5432 -sTCP:LISTEN`.
> O app dentro do Docker Compose usa `postgres:5432` pela rede interna, então essa
> configuração só afeta a execução do backend direto na máquina host.

### 2. Baixar Modelos Ollama
```bash
ollama pull llama3.2
ollama pull nomic-embed-text
```

### 3. Executar Aplicação
```bash
./mvnw spring-boot:run
```

As credenciais e URLs podem ser sobrescritas por variáveis de ambiente
(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `OLLAMA_BASE_URL`, `SERVER_PORT`,
`CORS_ALLOWED_ORIGINS`). Veja o modelo em [`.env.example`](.env.example) — nunca
versione o `.env` real.

### 4. Acessar aplicação (Angular servido pelo Spring Boot)
```
http://localhost:8080
```

O build Angular é servido pelo backend no mesmo jar (SPA fallback). A SPA vanilla antiga foi preservada como backup em `src/main/resources/vanilla-spa-backup/`.

### 5. Frontend Angular em modo desenvolvimento
Requer Node.js 24 LTS. Em outro terminal:

```bash
cd frontend
npm ci
npm start
```

- `http://localhost:4200` — Angular com proxy para `/api` e `/actuator`.
- `http://localhost:8080` — mesmo backend (Angular buildado + API).

Áreas conectadas à API real: transações (F3), categorias (F4), dashboard (F5), relatórios (F6), assistente (F7) e configurações/ferramentas de IA (F9), com confirmação antes de persistir ações e voz via Web Speech API (quando suportada pelo navegador). Tema salvo em `finance-voice.theme` (padrão escuro).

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
- `POST /api/v1/moderation/check` - Moderação explícita (`categories` como array)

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

A persistência usa Spring Data JPA/Hibernate com `ddl-auto: validate`: o Flyway é a
fonte da verdade do schema. Para usar o adaptador JDBC antigo como rollback
temporário, defina `APP_PERSISTENCE=jdbc`.

## 🧪 Testes

```bash
./mvnw verify

cd frontend
npm run lint
npm run test:ci
npm run build
```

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

5 ferramentas registradas para a IA:

1. `registerTransaction` - Registra receita/despesa
2. `checkBalance` - Consulta saldo
3. `listTransactions` - Lista por período
4. `getMonthlySummary` - Resumo mensal
5. `deleteTransaction` - Remove transação

## 📝 Licença

MIT
