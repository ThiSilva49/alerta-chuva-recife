# Alerta Chuva Recife

Painel que estima, **bairro a bairro**, o risco de **alagamento** e de **deslizamento** no Recife, cruzando a chuva que caiu, a chuva prevista e a **maré**.

No Recife, chuva forte com maré alta é o que alaga a cidade: os canais e rios não conseguem escoar para o mar. Nos morros, o perigo vem da chuva acumulada de vários dias, que encharca o solo das encostas. O projeto junta essas duas leituras num mapa que se atualiza sozinho.

![Passo a passo de boas-vindas destacando o mapa, com o simulador no cenário "pancada forte": bairros de planície em alerta máximo, morros em atenção](docs/tutorial.jpg)

> Projeto de portfólio. **Não é um alerta oficial.** Em emergência, ligue para a Defesa Civil do Recife: 0800 081 3400 ou 199.

## O que ele faz

- **Mapa ao vivo** de 36 bairros, coloridos por nível: Normal, Atenção, Alerta e Alerta máximo.
- **Detalhe do bairro**: chuva das últimas 3 h, 24 h e 3 dias, previsão para as próximas 6 h e 24 h, maré máxima e o motivo do alerta escrito em português ("Maré alta (1,3 m acima do nível médio) dificulta o escoamento").
- **Gráfico de chuva e maré** das 24 h antes e depois de agora, na mesma linha do tempo.
- **Atualização automática**: o backend busca a previsão a cada 30 min, grava o histórico e avisa o navegador por **Server-Sent Events**, sem a página precisar ficar perguntando.
- **Simulador "e se chovesse X?"**: controles de chuva e maré, mais cenários prontos (pancada forte, semana de inverno, temporal com maré alta), passando pelo mesmo cálculo do monitoramento real. Serve para entender o modelo e para demonstrar o painel na época seca.
- **Passo a passo de boas-vindas**: na primeira visita a tela escurece e um tutorial de 10 passos destaca cada parte do painel, com uma seta apontando o que está sendo explicado. Dá para pular a qualquer momento (botão ou Esc) e rever pelo botão "Como funciona".

![Simulador com o cenário "pancada forte": bairros de planície em alerta máximo, morros em atenção](docs/simulador.jpg)

## Arquitetura

```
Open-Meteo (chuva)  ─┐
Open-Meteo Marine   ─┤   Spring Boot (Java 21)                     Next.js + React
 (nível do mar)      └─► ├─ agendador (30 min)                     ├─ mapa (Leaflet)
                         ├─ CalculadoraRisco  ──► PostgreSQL/H2 ──► ├─ gráfico (Recharts)
                         ├─ API REST /api/...                       ├─ simulador
                         └─ SSE /api/eventos  ─────────────────────► └─ "ao vivo"
```

| Camada | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Data JPA, Flyway, RestClient, Bean Validation, SSE |
| Banco | H2 em arquivo (para rodar sem instalar nada) ou PostgreSQL (perfil `postgres`) |
| Frontend | Next.js 16, React 19, TypeScript, Tailwind CSS 4, Leaflet, Recharts |
| Qualidade | 23 testes (JUnit 5, AssertJ, MockMvc, MockRestServiceServer), ESLint, GitHub Actions |
| Infra | Docker e Docker Compose |

Os bairros são agrupados pelo ponto da grade de previsão (cerca de 5 km): os 36 bairros viram 10 pontos, pedidos numa **única chamada** à Open-Meteo. Bairros no mesmo ponto recebem a mesma chuva, que é o que a previsão consegue distinguir. Se a fonte cair, o sistema mantém a última avaliação e mostra o erro em `/api/status`; sem dado de maré, o cálculo segue sem esse agravante.

## Como o risco é calculado

A regra está em [`CalculadoraRisco.java`](backend/src/main/java/br/com/thisilva/alertachuva/risco/CalculadoraRisco.java) e é coberta por testes.

**Alagamento**

```
índice = (chuva últimas 3 h + prevista próximas 6 h) × fator maré × fator terreno
         + 20% da chuva das últimas 24 h
```

- *fator maré*: 1,0 com a maré até 0,5 m acima do nível médio, subindo até 1,5 com 1,3 m ou mais. Não vale para morro.
- *fator terreno*: 0,2 + 1,2 × suscetibilidade do bairro a alagar (de 0 a 1).
- Faixas: abaixo de 15 normal · 15 atenção · 35 alerta · 60 alerta máximo.

**Deslizamento** (só para bairros com encosta)

```
índice = (chuva últimos 3 dias + prevista próximas 24 h) × (0,4 + 1,2 × suscetibilidade a deslizar)
```

- Faixas: abaixo de 50 normal · 50 atenção · 100 alerta · 160 alerta máximo.

O nível do bairro é o pior dos dois.

**Limitações, com honestidade:** é uma heurística, não um modelo hidrológico. As suscetibilidades dos bairros e as coordenadas são estimativas do projeto, a partir do relevo e do histórico noticiado ([`V2__bairros.sql`](backend/src/main/resources/db/migration/V2__bairros.sql)). A previsão da Open-Meteo tem resolução de alguns quilômetros, então bairros vizinhos costumam receber a mesma chuva: a diferença entre eles vem sobretudo do terreno.

## API

| Método | Rota | O que devolve |
|---|---|---|
| GET | `/api/risco` | Última rodada: total por nível e todos os bairros, do mais grave ao menos grave |
| GET | `/api/risco/{slug}` | Situação do bairro, série de chuva e maré (±24 h) e histórico de níveis |
| GET | `/api/simulacao?chuva3h=&previsao6h=&chuva72h=&previsao24h=&mare=` | Risco de todos os bairros num cenário hipotético (nada é gravado) |
| GET | `/api/bairros` | Bairros monitorados |
| GET | `/api/status` | Hora da última atualização e último erro da fonte de dados |
| GET | `/api/eventos` | Stream SSE: evento `rodada` a cada atualização |

## Como rodar

**Sem Docker** (precisa de Java 21 e Node 20+):

```bash
# terminal 1: API em http://localhost:8080
cd backend
./mvnw spring-boot:run

# terminal 2: painel em http://localhost:3000
cd frontend
npm install
npm run dev
```

**Com Docker** (API + painel + PostgreSQL):

```bash
docker compose up --build
```

**Testes**

```bash
cd backend && ./mvnw test
cd frontend && npm run lint && npx tsc --noEmit
```

## Publicação (grátis, 24 h no ar)

O monitoramento roda sozinho: a API busca a previsão a cada 30 min (`alerta.intervalo`). Para não depender de um computador ligado:

| Parte | Serviço | Arquivo |
|---|---|---|
| Banco | [Neon](https://neon.tech) (PostgreSQL) | — |
| API | [Render](https://render.com), plano free, via Docker | [`render.yaml`](render.yaml) |
| Painel | [Vercel](https://vercel.com), pasta `frontend` | — |
| Manter a API acordada | GitHub Actions a cada 10 min | [`manter-acordado.yml`](.github/workflows/manter-acordado.yml) |

1. **Neon**: crie um projeto e copie host, banco, usuário e senha.
2. **Render**: *New > Blueprint*, escolha este repositório e preencha:
   - `DATABASE_URL` = a string de conexão do Neon, do jeito que ela vem (`postgresql://usuario:senha@host/banco?sslmode=require`); a API converte sozinha para JDBC
   - `DATABASE_USER` e `DATABASE_PASSWORD`: opcionais quando a URL já traz usuário e senha
   - `ALERTA_CORS_ORIGENS` = endereço do painel na Vercel (pode ajustar depois do passo 3)
3. **Vercel**: importe o repositório, *Root Directory* = `frontend` e a variável `NEXT_PUBLIC_API_URL` = endereço da API no Render.
4. **GitHub**: em *Settings > Secrets and variables > Actions > Variables*, crie `API_URL` com o endereço da API no Render.

O plano grátis do Render desliga a API depois de uns 15 min sem visitas; o passo 4 evita isso. O GitHub pausa jobs agendados de repositórios sem atividade há 60 dias: se acontecer, reative em *Actions*.

**Cota da Open-Meteo.** O Render grátis sai para a internet por IPs compartilhados com muitos outros serviços, e a Open-Meteo limita o uso diário por IP: de lá, as consultas voltavam com `429 Daily API request limit exceeded`. Por isso a API busca a previsão pelo painel na Vercel, que só repassa a consulta ([`/api/clima/previsao`](frontend/src/app/api/clima/previsao/route.ts) e [`/api/clima/mare`](frontend/src/app/api/clima/mare/route.ts), com os parâmetros permitidos fixos). O caminho fica em `ALERTA_OPENMETEOURL` e `ALERTA_MARINEURL` no [`render.yaml`](render.yaml); localmente a API vai direto na Open-Meteo.

## Estrutura

```
backend/
  src/main/java/br/com/thisilva/alertachuva/
    bairro/   entidade Bairro e terreno
    clima/    cliente da Open-Meteo e séries horárias
    risco/    cálculo, agendador e histórico de avaliações
    api/      controllers REST, simulação e SSE
  src/main/resources/db/migration/   esquema e bairros (Flyway)
frontend/
  src/components/   Painel, Mapa, GraficoBairro, Simulador, Tutorial
  src/app/api/clima/ repasse das consultas à Open-Meteo (usado pela API no Render)
  src/lib/          cliente da API e cores dos níveis
```

## Autor

**Thiago Silva**: desenvolvedor full stack no Observatório Econômico do Recife e estudante de Ciência da Computação na UNINASSAU.
[LinkedIn](https://www.linkedin.com/in/thiago-silva49/) · [GitHub](https://github.com/ThiSilva49)
