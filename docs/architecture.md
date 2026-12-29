# Arquitetura — Finance Voice AI

> Documento vivo. Toda nova funcionalidade deve seguir as regras abaixo.
> Contrato HTTP em [`api.md`](api.md).

## Visão em camadas

```
interfaces  →  application  →  domain
                   ↑
             infrastructure (implementa portas do domínio/aplicação)
```

| Camada | Responsabilidade | Pode depender de |
|---|---|---|
| `domain` | Entidades, value objects, invariantes e interfaces de repositório | Nada externo (só `java.*`) |
| `application` | Casos de uso, transações, orquestração, exceções de negócio | `domain` |
| `infrastructure` | Adaptadores: JPA (padrão), JDBC legado (rollback), Ollama/Spring AI, configuração | `application`, `domain` |
| `interfaces` | Controllers, DTOs, mapeamento de erro HTTP | `application` (DTOs não expõem domínio) |

O fluxo é sempre **interfaces → application → domain**. A infraestrutura entra por injeção de dependência, nunca é importada pela borda.

## As 6 regras

1. **Controller só traduz HTTP ↔ aplicação.** Nunca injeta repositório nem executa regra de negócio.
2. **Caso de uso mora em `application`.** É ele que valida, orquestra e abre transação.
3. **`domain` e `application` não conhecem Spring AI.** IA entra por portas (`port/`).
4. **Nenhuma entidade de domínio cruza a borda HTTP.** Sempre DTO de resposta.
5. **Relatório/dashboard usa projeção SQL.** Nunca `findAll()` + agregação em memória.
6. **Regra que cruza agregados é invariante**, não `if` no controller.

## Exceções e códigos HTTP

| Exceção | HTTP | Uso |
|---|---|---|
| `IllegalArgumentException` | 400 | Entrada inválida (tipo, UUID malformado, nome em branco) |
| `MethodArgumentNotValidException` | 400 | Bean Validation (`@Valid`) |
| `NotFoundException` | 404 | Recurso inexistente |
| `NoResourceFoundException` / `NoHandlerFoundException` | 404 | Rota inexistente |
| `HttpRequestMethodNotSupportedException` | 405 | Método HTTP não suportado na rota |
| `ConflictException` | 409 | Duplicidade ou recurso em uso |
| `GoneException` | 410 | Ação pendente expirada |
| `Exception` | 500 | Erro inesperado |

Todas são tratadas em `interfaces/rest/GlobalExceptionHandler`, que devolve o `ErrorResponse` padrão.

## Persistência (JPA)

- As entidades JPA vivem em `infrastructure/persistence/jpa` e **não cruzam** a fronteira da infraestrutura.
- O domínio continua com suas classes e portas (`CategoryRepository`, `TransactionRepository`); os adaptadores JPA fazem o mapeamento entidade ↔ domínio.
- O **Flyway** é a fonte da verdade do schema. O Hibernate roda com `ddl-auto: validate` (nunca cria/altera tabelas).
- Dashboard e relatórios usam **projeções SQL** (`JdbcDashboardRepository` com `JdbcTemplate`); nada de `findAll()` para somar em memória. JPA é usado para CRUD e filtros.
- `app.persistence=jpa` é o padrão. `app.persistence=jdbc` ativa os adaptadores JDBC antigos apenas como rollback temporário.

## Estado atual (após B8 + F3)

| Item | Status |
|---|---|
| Domínio sem framework | ✅ |
| Repositórios como portas | ✅ |
| `CategoryService` em `application` | ✅ |
| Controller de categoria magro | ✅ |
| Duplicação de `findOrCreateCategory` removida | ✅ |
| `GlobalExceptionHandler` na borda (`interfaces`) | ✅ |
| `TransactionService` em `application` | ✅ |
| DTO de transação sem vazar domínio | ✅ |
| Persistência JPA na infraestrutura (Flyway + validate) | ✅ |
| Adaptadores JDBC antigos (rollback via `app.persistence=jdbc`) | ⚠️ temporário |
| Dashboard com projeções SQL (B5) | ✅ |
| Relatórios mensal e por categoria (B6) | ✅ |
| Assistente com confirmação e histórico (B7) | ✅ |
| `AiChatPort` + adaptador Ollama na infraestrutura | ✅ |
| Ações pendentes com TTL e execução idempotente | ✅ |
| Alias `response` no chat (temporário até o cutover Angular) | ⚠️ temporário |
| Voz alinhada ao chat, sem moderação implícita (B8) | ✅ |
| Portas de embedding/moderação + adaptadores Ollama (B8) | ✅ |
| `/settings/ai` com modelos ativos (B8) | ✅ |
| Frontend Angular 22: scaffold, tooling, proxy e tipos (F1) | ✅ |
| Design system, layout, 6 rotas lazy e temas (F2) | ✅ |
| HTTP frontend com `API_BASE_URL` e erros normalizados (F2) | ✅ |
| Transações: lista, filtros, paginação, criação e exclusão (F3) | ✅ |
| Categorias: CRUD com filtro, renomeação e bloqueio quando em uso (F4) | ✅ |
| Dashboard conectado ao resumo real (F5) | ✅ |
| Relatórios mensal e por categoria (F6) | ✅ |
| Assistente Angular com chat/histórico/confirmação + voz Web Speech (F7/F8 base) | ✅ |
| Settings com `/settings/ai`, moderação e busca semântica (F9) | ✅ |
| CI do frontend | ⏳ adiado (decisão do usuário) |
| Resumo de relatório por IA | ⏳ futuro |

## Frontend Angular

- Cutover F10: o `Dockerfile` copia o build do Angular (`frontend/dist/.../browser`) para `src/main/resources/static` dentro da imagem e o Spring Boot serve a SPA (`SpaFallbackConfig` faz forward das rotas SPA para `index.html`). A SPA vanilla e o backup em `vanilla-spa-backup/` foram removidos do código (disponíveis apenas no histórico Git).
- `frontend/src/styles/` concentra o design system: `_tokens.scss` (paleta Dark Fintech + tema claro), reset, base, primitivos de componente e mixins. Nenhuma cor ou espaçamento deve ser repetido fora dos tokens.
- `layouts/main-layout/` é o shell autenticado por sessão única: sidebar agrupada, topbar, outlet e rodapé de status. Em telas pequenas a sidebar vira off-canvas com backdrop e fechamento por `Escape`.
- `features/` tem uma pasta lazy por área (`dashboard`, `assistant`, `transactions`, `categories`, `reports`, `settings`). Rotas usam `loadComponent` e títulos próprios; rota desconhecida redireciona para `/dashboard`.
- `core/theme/` resolve `dark | light | system`, persiste em `finance-voice.theme`, aplica `data-theme` e `color-scheme` no `<html>` e atualiza `theme-color`. O tema inicial é aplicado por um script inline em `index.html` para evitar flash.
- `core/http/` expõe `API_BASE_URL`, `joinApiUrl`, o interceptor que prefixa URLs relativas e o interceptor que normaliza falhas em `ApiError`. Serviços chamam caminhos relativos (`transactions`, `categories`).
- `core/services/` contém `TransactionService`, `CategoryService`, `DashboardService`, `ReportService` e `AssistantService`, que convertem DTOs em modelos de UI. `features/transactions/` faz lista/filtros/paginação/criação/exclusão; `features/categories/` faz CRUD com filtro local; `features/dashboard/` consome o resumo mensal; `features/reports/` consome relatórios; `features/assistant/` consome chat/histórico/confirmação e usa Web Speech API no browser (sem backend pago).
- `shared/ui/` contém `PageHeader`, `Card`, `EmptyState`, `Spinner`, `ThemeToggle` e o registro central de ícones. Ícones vêm de `@ng-icons/lucide`; a fonte Inter é self-hosted via `@fontsource/inter`, sem CDN.
- `core/status/app-status.service.ts` mantém o status e a sessão exibidos no rodapé, prontos para receber o estado real do assistente.

## Checklist para um novo caso de uso

1. A regra é de domínio? → entidade/value object em `domain`.
2. Precisa orquestrar repositórios/portas? → serviço em `application`.
3. Precisa de SQL específico (relatório)? → método de projeção no repositório.
4. A borda HTTP só chama o serviço e mapeia DTO → resposta.
5. Testes: domínio (invariantes), serviço (Mockito), controller (`@WebMvcTest`).
6. Atualizar `docs/api.md` se o contrato mudar.
