# Stack, licenças e custos

> Regra do projeto: **nada pago**. Todo componente abaixo é gratuito para uso
> pessoal/local e não exige cartão, assinatura, créditos ou chave de API.
> Última revisão: 12/12/2026.

## Backend

| Componente | Versão | Licença | Custo | Observação |
|---|---|---|---|---|
| Java (OpenJDK/Temurin) | 21 | GPLv2 + Classpath Exception | Gratuito | Runtime/compilador |
| Spring Boot | 3.4.1 | Apache 2.0 | Gratuito | Web, JDBC, Validation, Actuator |
| Spring Framework | 6.2.1 | Apache 2.0 | Gratuito | — |
| Spring AI | 1.0.0 | Apache 2.0 | Gratuito | Integração com Ollama |
| Spring Data JPA | 3.4.1 | Apache 2.0 | Gratuito | Persistência padrão |
| Hibernate ORM | 6.6.4.Final | LGPL 2.1 | Gratuito | Implementação JPA |
| Jakarta Persistence API | 3.1.0 | EPL 2.0 | Gratuito | Especificação JPA |
| Spring JDBC / JdbcTemplate | 6.2.1 | Apache 2.0 | Gratuito | Retido apenas como rollback (`app.persistence=jdbc`) |
| springdoc-openapi | 2.8.13 | Apache 2.0 | Gratuito | OpenAPI + Swagger UI |
| Flyway Community | 10.20.1 | Apache 2.0 | Gratuito | Apenas recursos da edição Community (`migrate`, `baseline`, `locations`) |
| PostgreSQL JDBC | 42.7.4 | BSD 2-Clause | Gratuito | Driver |
| HikariCP | 5.1.0 | Apache 2.0 | Gratuito | Pool JDBC |
| Hibernate Validator | 8.0.2 | Apache 2.0 | Gratuito | Bean Validation |
| Jackson | 2.18.2 | Apache 2.0 | Gratuito | JSON |
| Logback / SLF4J | 1.5.12 / 2.0.16 | EPL 1.0 / MIT | Gratuito | Logs |
| Lombok | 1.18.36 | MIT | Gratuito | Opcional, não vai para o jar |
| JUnit 5 / Mockito / AssertJ | via Boot | EPL 2.0 / MIT / Apache 2.0 | Gratuito | Testes |

Nenhuma dependência comercial, edição Enterprise ou recurso de assinatura é usada.

## Infraestrutura (Docker Compose)

| Imagem | Licença | Custo | Observação |
|---|---|---|---|
| `postgres:16` | PostgreSQL License (similar a BSD/MIT) | Gratuito | Banco local |
| `ollama/ollama` | MIT | Gratuito | Execução local dos modelos |
| `maven:3.9.6-eclipse-temurin-21` | Apache 2.0 | Gratuito | Build |
| `eclipse-temurin:21-jre-jammy` | GPLv2 + Classpath Exception | Gratuito | Runtime |

Não há banco gerenciado, storage, fila, e-mail ou hospedagem contratada.

## Modelos de IA (Ollama, local)

| Modelo | Licença | Custo | Observação |
|---|---|---|---|
| `llama3.2` | Llama 3.2 Community License | Gratuito | Licença própria da Meta (não é OSI); há limites de uso comercial em escala (>700M MAU) e política de uso aceitável |
| `nomic-embed-text` | Apache 2.0 | Gratuito | Embeddings locais |

Ambos rodam **localmente**. Nenhuma chamada para OpenAI, Anthropic, Google, Azure,
AWS ou similares. Nenhuma chave de API é necessária.

## Frontend (Angular 22 — em migração)

| Componente | Licença | Custo |
|---|---|---|
| Angular 22 / Angular CLI | MIT | Gratuito |
| Node.js 24 LTS | MIT | Gratuito |
| TypeScript | Apache 2.0 | Gratuito |
| Vitest | MIT | Gratuito |
| ESLint + angular-eslint | MIT | Gratuito |
| Prettier | MIT | Gratuito |
| `@hey-api/openapi-ts` | MIT | Gratuito |
| Chart.js + ng2-charts (previstos para F5) | MIT | Gratuito |
| `@ng-icons/core` + `@ng-icons/lucide` | MIT / ISC | Gratuito |
| `@fontsource/inter` (self-hosted) | OFL-1.1 | Gratuito |
| SCSS/Dart Sass | MIT | Gratuito |

Sem Angular Material, templates premium, CDNs ou fontes pagas. A SPA vanilla usa
CSS local e fontes do sistema; o frontend Angular usa a fonte Inter self-hosted via
`@fontsource/inter`, sem chamadas a serviços de fonte.

> `lucide-angular` foi descartado porque suas peer dependencies só aceitam Angular
> 13–21. O `@ng-icons` cobre os mesmos ícones Lucide e declara suporte a Angular 22.

## APIs do navegador

| Recurso | Custo | Observação |
|---|---|---|
| Web Speech `SpeechRecognition` | Gratuito | No Chrome/Edge o reconhecimento pode usar o serviço online do Google (sem chave/cobrança, mas exige internet e envia áudio para terceiros). O app já tem fallback para texto quando indisponível. |
| `speechSynthesis` (TTS) | Gratuito | Vozes locais do sistema/navegador |

## Serviços de desenvolvimento

| Serviço | Custo | Observação |
|---|---|---|
| Maven Central / repo.spring.io | Gratuito | Download de dependências |
| Docker Hub | Gratuito | Imagens públicas |
| GitHub (repo público) | Gratuito | Código e, futuramente, Actions no plano free |
| Ollama registry | Gratuito | Download dos modelos |

## Pontos de atenção (não são custos, mas podem virar)

1. **Docker Desktop** é gratuito para uso pessoal, educacional e empresas pequenas;
   empresas grandes podem precisar de assinatura. O projeto roda em Docker Engine/Compose.
2. **Licença do Llama 3.2** não é OSI: é gratuita, mas com termos da Meta. Para uso
   pessoal/local não há cobrança.
3. **Flyway**: não introduzir recursos das edições Teams/Enterprise (ex.: undo,
   relatórios, vault). O projeto usa só Community.
4. **Hibernate/JPA**: open source e gratuito; não usar extensões comerciais ou
   consultoria paga. O schema continua sob responsabilidade do Flyway.
5. **Web Speech no Chrome** é gratuito, porém externo/online. Manter o fallback de
   texto e não tornar o microfone obrigatório.
6. **Hospedagem**: o projeto roda localmente. Se um dia for publicado, usar apenas
   opção gratuita e manter o funcionamento local como caminho principal.

## Como repetir a auditoria

```bash
./mvnw dependency:tree -Dscope=runtime   # dependências Java
cat docker-compose.yml Dockerfile        # imagens
docker exec finance-ollama ollama list   # modelos locais
grep -rnE "api[_-]?key|token|secret|https?://" src/main/resources/static src/main/java
```

Critério: nenhum item pode exigir pagamento, cartão ou assinatura para funcionar.
