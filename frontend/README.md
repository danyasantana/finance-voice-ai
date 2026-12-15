# Finance Voice AI — Frontend Angular

Frontend Angular 22. No cutover (F10), o build é servido pelo Spring Boot em
`http://localhost:8080` (mesmo jar). Em desenvolvimento, roda em `http://localhost:4200`
com proxy para o backend. A SPA vanilla antiga está preservada em
`src/main/resources/vanilla-spa-backup/`.

## Requisitos

- Node.js 24 LTS (veja `.nvmrc`; o Angular 22 exige `^22.22.3 || ^24.15.0 || >=26.0.0`)
- npm 11+
- Backend rodando em `http://localhost:8080`

## Instalação

```bash
npm ci
```

## Desenvolvimento

Em um terminal, suba o backend na raiz do repositório:

```bash
./mvnw spring-boot:run
```

Em outro, suba o frontend:

```bash
npm start
```

O dev server usa `proxy.conf.json` para encaminhar `/api` e `/actuator` ao
backend, então não há CORS no desenvolvimento.

## Scripts

| Comando                | O que faz                                   |
| ---------------------- | ------------------------------------------- |
| `npm start`            | Sobe o dev server em `:4200` com proxy      |
| `npm run build`        | Build de produção em `dist/`                |
| `npm test`             | Vitest em modo watch                        |
| `npm run test:ci`      | Vitest uma vez, sem watch                   |
| `npm run lint`         | ESLint + angular-eslint                     |
| `npm run format`       | Prettier `--write`                          |
| `npm run format:check` | Prettier em modo verificação                |
| `npm run api:types`    | Gera tipos do OpenAPI em `src/app/core/api` |

## Tipos do OpenAPI

Com o backend rodando:

```bash
npm run api:types
```

Os arquivos gerados (`src/app/core/api`) são ignorados por ESLint e Prettier.
A geração usa [`@hey-api/openapi-ts`](https://heyapi.dev/) (MIT) porque o
`openapi-typescript` ainda declara peer dependency com TypeScript 5, enquanto o
Angular 22 usa TypeScript 6.

## Estrutura

```
src/
├── styles/        # tokens, reset, base, primitivos e mixins SCSS
└── app/
    ├── core/      # ambiente, HTTP (API_BASE_URL), tema, status e tipos da API
    ├── layouts/   # shell principal com sidebar, topbar e rodapé
    ├── shared/    # UI reutilizável e registro de ícones
    ├── features/  # dashboard, assistant, transactions, categories, reports, settings
    ├── app.config.ts  # providers globais (zoneless, HTTP, router, ícones)
    └── app.routes.ts  # rotas lazy
```

## Estado atual (F9)

- Angular 22 standalone + signals + zoneless
- Vitest, ESLint e Prettier configurados
- Design system Dark Fintech com tema claro e preferência `dark | light | system`
  persistida em `finance-voice.theme`
- Shell principal com sidebar agrupada, topbar, rodapé de status e menu mobile
- Seis áreas em rotas lazy, com títulos e redirecionamento de rota desconhecida
- Camada HTTP com `API_BASE_URL`, URLs relativas e falhas normalizadas em `ApiError`
- Transações: listagem com busca, filtros por período/tipo/categoria, paginação,
  criação de receitas/despesas e exclusão com confirmação inline
- Categorias: listagem com contadores, filtro por tipo, criação, renomeação
  inline e exclusão com confirmação (bloqueio quando em uso)
- Dashboard: resumo do mês (`MM-AAAA` na UI), cards, evolução mensal e despesas por categoria
- Relatórios: período `from/to`, série mensal (`/reports/monthly`) e despesas por categoria (`/reports/by-category`)
- Assistente: chat com histórico (`/chat/history`), envio (`/chat`), confirmação/cancelamento de `pendingAction` e limpeza de sessão
- Voz (gratuita, browser): ditado por Web Speech API com envio automático ao finalizar; leitura de respostas opcional (speechSynthesis)
- Settings: `/settings/ai` + ferramentas de moderação (`/moderation/check`) e busca semântica (`/embedding/search`)
- Fonte Inter self-hosted (`@fontsource/inter`) e ícones Lucide via `@ng-icons`
- Tipos OpenAPI gerados a partir do backend

CI ainda não configurado; a inclusão do GitHub Actions foi adiada por decisão
do usuário.
