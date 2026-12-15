# Finance Voice AI — Especificação do Frontend e Stack Tecnológica

> Documento de planejamento técnico e visual do Finance Voice AI.
>
> **Diretriz obrigatória:** todo o desenvolvimento deverá utilizar exclusivamente tecnologias, ferramentas, bibliotecas e serviços gratuitos. Não será permitido introduzir dependências pagas, assinaturas, licenças comerciais ou APIs externas que exijam pagamento.
>
> **Revisão de 10/12/2026:** decisão de migrar o frontend para Angular; contrato de API detalhado em [`docs/api.md`](docs/api.md) e OpenAPI em `/v3/api-docs`.

---

## 1. Visão Geral do Projeto

O **Finance Voice AI** é uma aplicação de gerenciamento financeiro pessoal com inteligência artificial, desenvolvida para permitir que usuários controlem suas finanças por meio de comandos de texto e voz.

A aplicação permitirá registrar despesas e receitas, consultar saldos, pesquisar transações e obter relatórios financeiros por meio de uma interface conversacional.

O projeto utilizará uma arquitetura separada entre frontend e backend:

- **Frontend:** Angular.
- **Backend:** Java com Spring Boot.
- **Inteligência Artificial:** Spring AI com Ollama.
- **Banco de dados:** PostgreSQL.

A proposta é construir uma aplicação moderna, responsiva, organizada e com identidade visual própria.

## 2. Restrição de Custos — Obrigatória

### 2.1 Regra principal

Todo o projeto deverá ser desenvolvido utilizando exclusivamente recursos gratuitos.

Não poderão ser utilizados:

- APIs comerciais com cobrança por requisição.
- Serviços de IA que dependam de créditos pagos.
- Bibliotecas com funcionalidades essenciais bloqueadas por assinatura.
- Templates premium.
- Componentes pagos.
- Fontes comerciais pagas.
- Serviços de hospedagem que exijam contratação.
- Ferramentas de desenvolvimento com licenças comerciais obrigatórias.
- Serviços externos que exijam cartão de crédito ou assinatura para funcionamento.

### 2.2 Estratégia para manter custo zero

A aplicação deverá priorizar:

1. Execução local durante o desenvolvimento.
2. Modelos de inteligência artificial executados pelo Ollama.
3. Banco de dados PostgreSQL.
4. Bibliotecas open source.
5. Hospedagem gratuita, quando necessária e disponível.
6. Recursos nativos dos navegadores.
7. Ferramentas gratuitas de desenvolvimento e testes.

**Importante:** planos gratuitos de hospedagem podem possuir limites de armazenamento, processamento, disponibilidade e tráfego. Nenhum recurso que dependa de um plano pago deverá ser considerado obrigatório para o funcionamento do projeto.

O custo zero é um requisito arquitetural, não apenas uma preferência.

---

# 3. Stack Tecnológica

## 3.1 Frontend

| Tecnologia | Finalidade | Licença/custo |
|---|---|---|
| Angular 22 | Framework principal | Gratuito |
| Node.js 24 LTS | Runtime de build e desenvolvimento | Gratuito |
| TypeScript | Linguagem de programação | Gratuito |
| Vitest | Testes unitários do frontend | Gratuito |
| HTML5 | Estrutura das páginas | Gratuito |
| SCSS | Estilização | Gratuito |
| Angular Router | Navegação | Gratuito |
| Angular HttpClient | Comunicação HTTP | Gratuito |
| Angular Signals | Gerenciamento de estado reativo | Gratuito |
| Chart.js | Construção de gráficos | Gratuito |
| ng2-charts | Integração Chart.js com Angular | Gratuito |
| Lucide Angular | Ícones | Gratuito |
| Web Speech API | Reconhecimento e síntese de voz | API nativa do navegador |

A preferência será por componentes Angular standalone, organização por funcionalidades e tipagem forte com TypeScript.

Não será necessário utilizar frameworks CSS pagos ou templates comerciais.

## 3.2 Backend

| Tecnologia | Finalidade | Licença/custo |
|---|---|---|
| Java 21 | Linguagem principal | Gratuito |
| Spring Boot 3.4.1 | Framework backend | Gratuito |
| Spring AI 1.0.0 | Integração com IA | Gratuito |
| Spring Web | Construção de APIs REST | Gratuito |
| Spring JDBC | Persistência de dados (legado/rollback) | Gratuito |
| Spring Data JPA / Hibernate | Persistência padrão | Gratuito |
| springdoc-openapi | Contrato OpenAPI e Swagger UI | Gratuito |
| Maven | Gerenciamento de dependências | Gratuito |

O backend será responsável pela lógica financeira, validações, persistência, integração com IA e disponibilização dos endpoints REST.

## 3.3 Inteligência Artificial

| Tecnologia | Finalidade | Licença/custo |
|---|---|---|
| Ollama | Execução local dos modelos | Gratuito |
| Llama 3.2 | Chat Completion | Modelo disponível gratuitamente |
| nomic-embed-text | Embeddings | Modelo disponível gratuitamente |
| Spring AI | Integração com modelos | Gratuito |

A inteligência artificial deverá funcionar localmente, sem dependência de serviços externos pagos.

Funcionalidades previstas:

- Interpretação de comandos financeiros.
- Tool Calling.
- Busca semântica de transações.
- Respostas conversacionais.
- Resumos financeiros.
- Moderação de conteúdo.

A disponibilidade dos modelos dependerá dos recursos de hardware da máquina utilizada.

## 3.4 Banco de Dados

| Tecnologia | Finalidade | Licença/custo |
|---|---|---|
| PostgreSQL 16 | Banco de dados relacional | Gratuito |
| Docker | Containerização | Gratuito para uso pessoal nas condições da licença |
| Docker Compose | Orquestração local | Gratuito |

O banco deverá armazenar:

- Transações financeiras.
- Categorias.
- Receitas.
- Despesas.
- Dados necessários aos relatórios.
- Informações de suporte às funcionalidades de IA.

## 3.5 Ferramentas de Desenvolvimento

| Ferramenta | Finalidade |
|---|---|
| Visual Studio Code | Desenvolvimento frontend |
| IntelliJ IDEA Community ou VS Code | Desenvolvimento backend |
| Git | Controle de versão |
| GitHub | Repositório do projeto |
| Postman ou Bruno | Testes de API |
| DBeaver Community | Administração do PostgreSQL |
| Docker Desktop | Ambiente de containers |
| Chrome ou Firefox | Testes de interface |

Todas as ferramentas deverão ser utilizadas em suas modalidades gratuitas.

---

# 4. Identidade Visual

## 4.1 Conceito

O Finance Voice AI deverá possuir uma identidade visual de fintech moderna, combinando:

- Minimalismo.
- Tecnologia.
- Inteligência artificial.
- Organização financeira.
- Clareza das informações.
- Facilidade de utilização.

A interface não deverá parecer apenas um chatbot com gráficos. O objetivo é transmitir a sensação de uma plataforma financeira completa.

## 4.2 Paleta de Cores

A direção visual inicial será baseada no tema Dark Fintech.

| Elemento | Cor |
|---|---|
| Fundo principal | `#0B1120` |
| Sidebar | `#111827` |
| Cards | `#172033` |
| Verde principal | `#10B981` |
| Verde secundário | `#34D399` |
| Texto principal | `#F8FAFC` |
| Texto secundário | `#94A3B8` |
| Despesas | `#F87171` |
| Alertas | `#FBBF24` |

O verde será utilizado para representar receitas, saldos positivos e ações principais.

O vermelho será reservado para despesas e situações que exigem atenção.

## 4.3 Diretrizes de Interface

- Layout responsivo.
- Sidebar com navegação principal.
- Cards financeiros com informações resumidas.
- Gráficos com boa legibilidade.
- Ícones consistentes.
- Animações discretas.
- Feedback visual para operações.
- Estados de carregamento.
- Mensagens de erro compreensíveis.
- Suporte a dispositivos móveis.

O tema claro poderá ser implementado posteriormente, mantendo a possibilidade de alternância entre temas.

---

# 5. Estrutura de Navegação

A aplicação será organizada em seis áreas principais.

## 5.1 Dashboard

Tela inicial da aplicação.

Funcionalidades:

- Saldo disponível.
- Total de receitas.
- Total de despesas.
- Evolução financeira mensal.
- Gráfico de receitas e despesas.
- Distribuição de despesas por categoria.
- Últimas transações.
- Resumo financeiro.

## 5.2 Assistente de IA

Principal diferencial da aplicação.

Funcionalidades:

- Conversação por texto.
- Reconhecimento de voz.
- Transcrição de comandos.
- Síntese de voz.
- Histórico de conversas.
- Interpretação de solicitações financeiras.
- Tool Calling.
- Confirmação de operações antes da execução.

Exemplos de comandos:

- "Registre uma despesa de 85 reais com alimentação."
- "Quanto gastei neste mês?"
- "Quais foram minhas maiores despesas?"
- "Mostre minhas receitas dos últimos três meses."
- "Qual é meu saldo atual?"

A interface deverá apresentar uma prévia dos dados interpretados antes de executar operações financeiras.

## 5.3 Transações

Gerenciamento completo das movimentações financeiras.

Funcionalidades:

- Listagem de transações.
- Cadastro de receitas.
- Cadastro de despesas.
- Exclusão de transações.
- Pesquisa.
- Filtros por período.
- Filtros por categoria.
- Identificação do tipo de movimentação.

## 5.4 Categorias

Organização das movimentações financeiras.

Categorias iniciais sugeridas:

- Alimentação.
- Transporte.
- Moradia.
- Saúde.
- Educação.
- Lazer.
- Compras.
- Outros.

A possibilidade de criar categorias personalizadas poderá ser implementada conforme a evolução do backend.

## 5.5 Relatórios

Análise das movimentações financeiras.

Funcionalidades:

- Relatório mensal.
- Receitas por período.
- Despesas por período.
- Despesas por categoria.
- Comparativo entre meses.
- Evolução do saldo.
- Resumo financeiro gerado pela IA.

## 5.6 Configurações

Área para preferências da aplicação.

Funcionalidades previstas:

- Configuração de voz.
- Preferência de tema.
- Preferências de acessibilidade.
- Configuração de reprodução de áudio.
- Informações sobre o modelo de IA.
- Configurações gerais.

---

# 6. Arquitetura Angular

O frontend deverá utilizar organização por funcionalidades (*Feature-Based Architecture*).

Estrutura inicial proposta:

```text
frontend/
├── src/
│   ├── app/
│   │   ├── core/
│   │   │   ├── services/
│   │   │   ├── interceptors/
│   │   │   └── guards/
│   │   │
│   │   ├── shared/
│   │   │   ├── components/
│   │   │   ├── directives/
│   │   │   └── pipes/
│   │   │
│   │   ├── features/
│   │   │   ├── dashboard/
│   │   │   ├── assistant/
│   │   │   ├── transactions/
│   │   │   ├── categories/
│   │   │   ├── reports/
│   │   │   └── settings/
│   │   │
│   │   ├── layouts/
│   │   │   └── main-layout/
│   │   │
│   │   ├── models/
│   │   │
│   │   ├── app.component.ts
│   │   ├── app.config.ts
│   │   └── app.routes.ts
│   │
│   ├── assets/
│   ├── styles/
│   └── index.html
│
├── public/
├── angular.json
├── package.json
└── tsconfig.json
```

### Diretrizes de arquitetura

- Componentes standalone.
- Separação entre componentes e serviços.
- Interfaces e modelos TypeScript.
- Serviços independentes para comunicação com APIs.
- Angular Router para navegação.
- Signals para estado reativo quando apropriado.
- Tratamento centralizado de erros HTTP.
- Lazy Loading das funcionalidades.
- Componentes reutilizáveis.
- Separação entre regras de apresentação e regras de negócio.

---

# 7. Integração Frontend e Backend

O Angular deverá consumir os endpoints REST disponibilizados pelo Spring Boot.

O contrato completo (convenções, DTOs e exemplos) está em [`docs/api.md`](docs/api.md) e no OpenAPI em `/v3/api-docs`.

| Serviço Angular | Endpoint |
|---|---|
| ChatService | `POST /api/v1/chat` (com `pendingAction` e confirmação) |
| TransactionService | `/api/v1/transactions` (filtros, paginação, edição) |
| CategoryService | `/api/v1/categories` |
| DashboardService | `GET /api/v1/dashboard/summary` |
| ReportService | `/api/v1/reports/*` |
| VoiceService | `POST /api/v1/voice/command` |
| EmbeddingService | `POST /api/v1/embedding/search` |
| ModerationService | `POST /api/v1/moderation/check` |
| SettingsService | `GET /api/v1/settings/ai` |

### Organização dos serviços

```text
core/
└── services/
    ├── chat.service.ts
    ├── transaction.service.ts
    ├── voice.service.ts
    ├── embedding.service.ts
    └── moderation.service.ts
```

A URL do backend deverá ser configurável por ambiente.

Durante o desenvolvimento, deverá ser utilizado um proxy Angular para encaminhar as requisições `/api` ao Spring Boot.

Não deverão existir regras financeiras implementadas exclusivamente no frontend. O backend continuará sendo responsável pelas validações e operações definitivas.

---

# 8. Voz e Experiência Conversacional

A experiência de voz será um dos principais diferenciais do projeto.

A implementação utilizará a Web Speech API, por meio dos recursos disponíveis no navegador.

### Reconhecimento de voz

Responsável por transformar comandos falados em texto.

### Síntese de voz

Responsável por reproduzir as respostas da IA em áudio.

### Interface do assistente

Deverá apresentar:

- Botão de gravação.
- Indicador de gravação.
- Animação de ondas sonoras.
- Texto transcrito.
- Histórico de mensagens.
- Indicador de processamento.
- Resposta da IA.
- Opção de reprodução de áudio.
- Prévia e confirmação de operações.

**Limitação importante:** a Web Speech API depende do suporte do navegador e pode apresentar diferenças de implementação. O reconhecimento de voz também pode utilizar serviços do próprio navegador, portanto não deve ser considerado necessariamente processamento local ou offline.

---

# 9. Plano de Desenvolvimento

O desenvolvimento será dividido em fases, com o backend preparado antes das telas que dependem dele.

| Fase | Entrega |
|---|---|
| 1 | Contrato OpenAPI, variáveis de ambiente, CORS e higiene de logs |
| 2 | Schema do banco e migrações versionadas |
| 3 | API de categorias |
| 4 | API de transações com filtros, paginação e edição |
| 5 | API do dashboard |
| 6 | API de relatórios |
| 7 | Assistente com operações pendentes e confirmação |
| 8 | Alinhamento de voz, busca semântica e moderação |
| 9 | Configuração Angular, estrutura e ferramentas |
| 10 | Design System e identidade visual |
| 11 | Layout principal, sidebar e navegação |
| 12 | Gerenciamento de transações |
| 13 | Gerenciamento de categorias |
| 14 | Dashboard financeiro |
| 15 | Relatórios e gráficos |
| 16 | Assistente conversacional e voz |
| 17 | Configurações, cutover, testes e refinamento visual |

Cada fase deverá possuir entregas verificáveis antes de avançar para a seguinte. O plano detalhado, com datas e critérios de saída, está no plano de execução do projeto.

---

# 10. Testes e Qualidade

Ferramentas gratuitas previstas:

| Ferramenta | Finalidade |
|---|---|
| Vitest | Testes unitários e de componentes no Angular |
| Testing Library | Testes de componentes focados no usuário |
| Playwright | Testes end-to-end |
| JUnit 5 | Testes backend |
| Mockito | Simulação de dependências |
| MockMvc | Testes dos endpoints REST |
| Testcontainers | Testes de integração com PostgreSQL |
| Postman ou Bruno | Testes de API manuais |

Critérios de qualidade:

- Componentes testáveis.
- Serviços independentes.
- Tratamento de falhas.
- Validação de formulários.
- Responsividade.
- Acessibilidade.
- Consistência visual.
- Tipagem adequada.
- Código organizado.
- Ausência de dependências desnecessárias.

---

# 11. Segurança e Confiabilidade

Como a aplicação trabalha com informações financeiras, deverão ser adotadas algumas precauções:

- Não armazenar senhas ou informações sensíveis no frontend.
- Não confiar em valores financeiros enviados pelo cliente sem validação.
- Validar operações no backend.
- Solicitar confirmação antes de executar comandos financeiros interpretados pela IA.
- Impedir exclusões acidentais.
- Tratar erros de comunicação.
- Não expor credenciais ou configurações internas do Ollama.
- Utilizar validações de entrada.
- Evitar registrar dados financeiros sensíveis em logs desnecessários.

A interface deverá deixar claro quando uma operação foi apenas interpretada e quando foi efetivamente persistida.

---

# 12. Critérios de Aceitação do Frontend

O frontend será considerado funcional quando:

- [ ] Angular estiver configurado e executando.
- [ ] O contrato OpenAPI estiver publicado e o frontend consumir tipos compatíveis.
- [ ] A navegação entre as páginas estiver funcionando.
- [ ] O dashboard apresentar informações financeiras.
- [ ] O histórico de transações estiver integrado.
- [ ] O cadastro e a exclusão de transações funcionarem.
- [ ] A listagem de transações oferecer busca, filtros por período/categoria e paginação.
- [ ] As categorias puderem ser criadas, renomeadas e removidas, com bloqueio quando em uso.
- [ ] Os relatórios apresentarem dados reais do backend.
- [ ] O assistente aceitar mensagens de texto.
- [ ] O reconhecimento de voz estiver implementado em navegadores compatíveis.
- [ ] A síntese de voz estiver implementada em navegadores compatíveis.
- [ ] As operações financeiras exigirem confirmação quando originadas por comandos da IA.
- [ ] Exclusões solicitadas pela IA também exigirem confirmação.
- [ ] A interface funcionar em dispositivos móveis.
- [ ] Os erros forem apresentados de maneira compreensível.
- [ ] Os testes principais estiverem implementados.
- [ ] Não houver dependências obrigatoriamente pagas.

---

# 13. Diretriz Final do Projeto

O Finance Voice AI deverá ser desenvolvido com foco em qualidade de código, experiência do usuário, arquitetura organizada e integração eficiente entre Angular, Spring Boot e Spring AI.

A prioridade não será adicionar a maior quantidade possível de bibliotecas, mas utilizar corretamente as ferramentas necessárias.

**Restrição inegociável: custo zero.**

Qualquer nova tecnologia, biblioteca, serviço ou ferramenta proposta durante o desenvolvimento deverá passar pela seguinte avaliação:

1. É gratuita?
2. Possui licença compatível com o projeto?
3. Sua funcionalidade essencial pode ser utilizada sem assinatura?
4. Existe alguma dependência de créditos pagos?
5. Existe uma alternativa gratuita caso o serviço deixe de oferecer seu plano gratuito?

Se uma solução depender de pagamento para funcionar, ela deverá ser descartada e substituída por uma alternativa gratuita.

O objetivo é entregar uma aplicação completa, funcional e apresentável como projeto de portfólio, sem criar custos de desenvolvimento, execução ou manutenção obrigatórios.