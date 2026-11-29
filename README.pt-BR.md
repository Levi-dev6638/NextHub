# NextHub — Mural de Oportunidades

[English](README.md) · **Português (Brasil)**

Eu criei o NextHub para reunir estágios, cursos, trabalhos freelancer e eventos em um mural pesquisável e personalizado para estudantes.

## Problema e solução

Percebi que estudantes encontram oportunidades espalhadas por redes sociais, grupos de conversa e murais físicos. Por isso, centralizei os anúncios no NextHub para ajudar cada estudante a encontrar opções relevantes, manter currículo e interesses no perfil, salvar oportunidades e acompanhar candidaturas. Também incluí um fluxo para empresas publicarem anúncios e gerenciarem candidatos.

## Funcionalidades do MVP

- Implementei cadastro, login e logout para estudantes e empresas.
- Criei o perfil do estudante com uma área de interesse selecionada, cursos, formação, formato desejado e disponibilidade.
- Adicionei upload de currículo PDF (máximo de 5 MB) e controle de acesso para o candidato e a empresa correspondente.
- Implementei listagem, busca textual e filtros por tipo, formato e área. A busca textual também considera o assunto.
- Incluí detalhes de oportunidades, recomendações explicáveis, favoritos e candidaturas internas ou externas.
- Permiti que empresas criem, editem e encerrem oportunidades, analisem candidatos e atualizem o status das candidaturas. Coloquei o acesso ao currículo dentro do perfil do candidato e deixei a atualização de status junto à ação de perfil. Estudantes também podem retirar as próprias candidaturas.
- Configurei notificações derivadas das candidaturas para serem marcadas como lidas ao serem abertas; a bolinha aparece somente enquanto houver itens não lidos neste navegador.
- Desenvolvi uma interface responsiva com tema claro/escuro, navegação por perfil e barra mobile fixa que respeita a área segura do dispositivo. Mantive as colunas da grade de favoritos mesmo com poucos itens, animei o indicador das abas e centralizei os detalhes das oportunidades em um modal com rolagem interna.
- Preparei dados fictícios para a demonstração: 20 oportunidades, 10 usuários, 14 candidaturas e 3 favoritos.

No fluxo de candidatura interna, exijo um currículo. Para anúncios externos, direciono o estudante ao endereço de inscrição publicado. Calculo até três recomendações deterministicamente a partir da área de interesse selecionada, dos nomes dos cursos e do formato desejado; a aplicação não chama serviços externos de IA.

## Tecnologias

- **Front-end:** escolhi React 18, Vite 6, JavaScript e CSS.
- **Back-end:** escolhi Java 25, Spring Boot 3.5.7, Spring Data JPA, Hibernate 6 e Bean Validation.
- **Persistência:** uso SQLite e arquivos locais no desenvolvimento; para hospedagem, configurei PostgreSQL e Supabase Storage privado.
- **Testes e qualidade:** uso JUnit 5, Spring Boot Test, Maven, ESLint e GitHub Actions.

## Estrutura do repositório

```text
.
├── Back-end/
│   ├── src/main/java/br/com/nexthub/
│   ├── src/main/resources/application.properties
│   ├── src/main/resources/db/migration/
│   ├── data/nexthub.sqlite
│   ├── uploads/
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── public/
│   └── eslint.config.js
├── .github/workflows/ci.yml
├── .env.example
├── scripts/maven-wrapper.mjs
├── package.json              # Scripts de desenvolvimento e teste da raiz
└── README.pt-BR.md
```

Organizo `frontend/` e `Back-end/` como a única aplicação ativa. O build Maven inclui os dados fictícios de `backend/data/seed.json`. O seed só é executado quando habilitado e insere registros ausentes sem atualizar usuários, oportunidades, candidaturas ou favoritos existentes. Mantenho os dados locais de execução no SQLite e faço cópias de segurança de `Back-end/data/nexthub.sqlite` antes de qualquer manutenção manual.

## Pré-requisitos e instalação

- Java 25 ou superior.
- Node.js 22.13 ou superior e npm.
- Maven Wrapper incluído em `Back-end/`.

Para preparar o projeto, executo estes comandos na raiz do repositório:

```sh
npm ci
npm --prefix frontend ci
copy .env.example .env
```

No macOS/Linux, use `cp .env.example .env` no lugar de `copy`. O `.env` da raiz configura o proxy do Vite; `VITE_API_URL` usa `http://localhost:8080/api` por padrão. Os demais valores do `.env.example` são referências para deploy e não são carregados pelo Spring a partir do `.env` da raiz. Opcionalmente, o back-end carrega `Back-end/.env` antes de iniciar o Spring; se o arquivo não existir, usa os padrões de `application.properties`. Variáveis já definidas no sistema operacional têm prioridade. Não defina `SPRING_PROFILES_ACTIVE=prod` para o desenvolvimento local: sem essa configuração, o SQLite e o armazenamento local continuam sendo usados.

## Executar localmente

Para executar o NextHub, abro dois terminais na raiz do repositório.

Terminal 1 — API (PowerShell):

```sh
cd Back-end
.\mvnw.cmd spring-boot:run
```

Como alternativa, execute `npm run dev:backend` na raiz do repositório. No Git Bash, macOS ou Linux:

```sh
cd Back-end
bash ./mvnw spring-boot:run
```

Terminal 2 — Vite:

```sh
npm run dev:frontend
```

Depois, acesso <http://localhost:5173/#/mural>; o Vite encaminha as requisições `/api` para a origem configurada em `VITE_API_URL`.

Configurei o back-end para criar ou atualizar `Back-end/data/nexthub.sqlite` com Hibernate (`ddl-auto=update`) sem apagar dados existentes. O seed local fica habilitado por padrão e é idempotente; em produção, permanece desabilitado por padrão. Também posso configurar a origem permitida pelo CORS com `NEXTHUB_CORS_ALLOWED_ORIGIN` (padrão: `http://localhost:5173`).

Para demonstrar os fluxos, uso estas contas fictícias, ambas com a senha `demo1234`:

- Estudante: `ana@nexthub.demo`
- Empresa: `talentos@nexthub.demo`

## Front-end

Organizei o front-end com React, JSX, Vite e `HashRouter` do React Router; as rotas da aplicação aparecem após `#` (por exemplo, `http://localhost:5173/#/mural`). Coloquei as páginas em `frontend/src/pages/`, os componentes compartilhados em `frontend/src/components/`, as chamadas de API em `frontend/src/services/api.js` e o proxy Vite em `frontend/vite.config.js`. O front-end envia requisições `/api` e usa o rewrite da Vercel em produção.

## Endpoints da API

Na API Java, mantive os contratos usados pelo frontend:

- Autenticação: `POST /api/auth/register`, `/api/auth/login` e `/api/auth/logout`; `GET /api/me`.
- Perfil: `PATCH /api/profile`.
- Oportunidades: `GET` e `POST /api/opportunities`; `PATCH` e `DELETE /api/opportunities/{id}`; `GET /api/company/opportunities`.
- Favoritos: `GET /api/favorites` e `POST /api/favorites/{id}`.
- Candidaturas: `GET /api/applications`, `POST /api/applications/{id}`, `PATCH /api/applications/{id}` e `DELETE /api/applications/{id}` para o estudante dono retirar a própria candidatura.
- Currículos: `POST /api/resume` e `GET /api/resume/{id}`.

## Testes e lint

```sh
npm run lint:frontend
npm run build:frontend
npm --prefix frontend run test:e2e
```

Para validar a API, executo os testes Java em um terminal separado. No PowerShell:

```sh
cd Back-end
.\mvnw.cmd test
```

No Git Bash, macOS ou Linux:

```sh
cd Back-end
bash ./mvnw test
```

Atualmente, a suíte Maven cobre inicialização do back-end, fluxos de perfil e candidatura, idempotência do seed, carregamento de ambiente e montagem da requisição para Supabase Storage. Os 14 testes de navegador cobrem cadastro e login, candidaturas, publicação pela empresa, leitura de notificações, perfil e currículo de candidatos, interações de cards, abas, modais e navegação mobile durante a rolagem. Para rodar os testes de navegador, instalo o Chromium uma vez e executo:

```sh
cd frontend
npm ci
npx playwright install chromium
npm run test:e2e
```

Configurei o Playwright para iniciar a API e o Vite automaticamente e usar um SQLite temporário, separado do meu banco local.

## CI

Configurei o GitHub Actions para executar em pull requests direcionados à `main` e em pushes na `main`. O workflow instala as dependências Node e o Chromium, executa lint e build do front-end, testes do back-end e fluxos de caminho feliz com Playwright. Mantive essa configuração em `.github/workflows/ci.yml`. O workflow valida alterações; não contém uma etapa de deploy. Consulte o GitHub Actions para verificar uma execução específica.

## Persistência e segurança

Modelei tabelas para usuários, oportunidades, candidaturas, favoritos e currículos. A autenticação usa sessões HTTP no servidor e senhas com hash BCrypt. No desenvolvimento local, uso SQLite, Hibernate (`ddl-auto=update`), armazenamento local de arquivos e sessões em memória. No perfil `prod`, uso PostgreSQL, Flyway e sessões JDBC; o schema do Spring Session é gerenciado pela migration V2 e a inicialização automática de schema do Spring Session fica desabilitada. Em produção, os currículos ficam no Supabase Storage privado. A API valida PDFs de até 5 MB e autoriza o download pelo dono do currículo ou por uma empresa que recebeu candidatura desse estudante para uma de suas oportunidades. A chave de serviço do Supabase fica somente no back-end. O seed de produção é controlado por `NEXTHUB_SEED_ENABLED` e usa `false` por padrão.

## Configuração de hospedagem em produção

O back-end de produção roda no Render e usa PostgreSQL e Storage privado do Supabase. `frontend/vercel.json` está configurado para encaminhar `/api/*` à API Render em `https://nexthub-backend.onrender.com`. O repositório registra essa integração, mas não confirma a disponibilidade atual dos serviços nem o estado do deploy do front-end na Vercel. O GitHub Actions executa verificações; não é o pipeline de deploy.

A configuração de produção é:

1. **Supabase:** PostgreSQL e um bucket privado de Storage chamado `nexthub-resumes` são usados pela API de produção. `SUPABASE_URL` deve conter somente a origem do projeto, como `https://<project-ref>.supabase.co`, sem `/storage/v1` ou outro caminho. O banco usa os dados de conexão do pooler em modo Session.
2. **Render:** a API é construída a partir da raiz do repositório com `Back-end/Dockerfile`; o Dockerfile compila com o Maven Wrapper e o perfil `production`. O servidor usa a porta de `PORT` (padrão `8080`) e disponibiliza `/actuator/health`.
3. **Vercel:** configure `frontend/` como diretório do projeto. O Vite gera `dist/` e o rewrite existente encaminha `/api/*` ao Render para manter as sessões do navegador same-origin. O destino já aponta para a URL configurada da API; altere-o somente se a origem mudar.

O banco de produção não tinha histórico Flyway quando recebeu baseline na versão `0`; os logs de implantação confirmaram a execução bem-sucedida de V1 e V2, chegando à versão `2`. V1 cria as tabelas da aplicação e V2 cria as tabelas do Spring Session JDBC. Inicializações posteriores usam o histórico existente e não reaplicam essas migrations concluídas.

Configure estes valores no painel do Render, nunca no código-fonte ou no front-end:

| Variável | Valor |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DATABASE_URL` | `jdbc:postgresql://<host-do-pooler>:5432/postgres?sslmode=require` |
| `DATABASE_USERNAME` | Usuário exato mostrado pelo Supabase para o pooler |
| `DATABASE_PASSWORD` | Senha do banco Supabase |
| `SUPABASE_URL` | Somente a origem: `https://<project-ref>.supabase.co` |
| `SUPABASE_STORAGE_BUCKET` | `nexthub-resumes` |
| `SUPABASE_SERVICE_ROLE_KEY` | Chave de serviço do projeto; segredo exclusivo do back-end |
| `NEXTHUB_CORS_ALLOWED_ORIGIN` | URL HTTPS exata do front-end Vercel |
| `NEXTHUB_SEED_ENABLED` | `false` |
| `DATABASE_POOL_MAX` | `5` (opcional) |
| `SESSION_TIMEOUT` | `30m` (opcional) |

No `.env.example`, `VITE_API_URL` configura o proxy local do Vite; as demais entradas são placeholders de deploy e o Spring não carrega o arquivo da raiz. O carregador opcional do back-end lê `Back-end/.env` antes do Spring, mas variáveis do sistema operacional têm prioridade. Configure valores de produção nos painéis dos provedores; não envie chaves, senhas ou arquivos `.env` ao Git. Mantenha o bucket privado e nunca configure a chave de serviço na Vercel. O seed de demonstração fica desabilitado por padrão em `prod`; se precisar carregar dados de demonstração, habilite-o para uma inicialização controlada com uma única instância e depois restaure `false`.

**Limitações de hospedagem:** planos gratuitos podem suspender ou pausar serviços, impor limites de recursos ou usar sistemas de arquivos efêmeros; esses comportamentos e cotas mudam. Não dependa do SQLite nem de arquivos locais para dados persistentes em produção e mantenha backups verificados para registros importantes. Esta configuração é voltada a demonstração e avaliação, salvo se os serviços e controles operacionais forem atualizados. Currículos contêm dados pessoais; use dados fictícios até definir consentimento, retenção e requisitos de privacidade.

Referências oficiais: [planos Supabase](https://supabase.com/pricing), [conexões PostgreSQL do Supabase](https://supabase.com/docs/guides/database/connecting-to-postgres), [buckets privados](https://supabase.com/docs/guides/storage/buckets/fundamentals), [limites Render Free](https://render.com/docs/free) e [plano Hobby da Vercel](https://vercel.com/docs/plans/hobby).

Antes do deploy, valide localmente:

```sh
npm run lint:frontend
npm run build:frontend
npm test
cd Back-end
.\mvnw.cmd -Pproduction -DskipTests package
```

Também confirme no ambiente hospedado `/actuator/health`, login e persistência de sessão, cadastro/candidatura e upload/download de um PDF. Teste que um estudante e uma empresa sem autorização não conseguem baixar currículos alheios. O build Docker e a integração real com Supabase precisam ser verificados no provedor, pois dependem de Docker e credenciais/serviços externos.

## Equipe

- **Minha turma:** TDS — turmas mistas 6570, 6756 e 6863
- **Tech lead:** Levi (`Levi-dev6638`)
- **Responsável pela apresentação:** Lucas (`martinszvx`)
- **Integrante:** Giovana (`Giovana-Bernardes`)

## Links

- **Repositório:** <https://github.com/Levi-dev6638/NextHub>
- **API de produção:** <https://nexthub-backend.onrender.com>
- **Status do front-end Vercel:** consulte o painel do projeto
