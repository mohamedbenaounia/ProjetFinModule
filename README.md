# E-Bank — Architecture micro-services (Parties 1, 2, 3)

Projet Spring Boot / Spring Cloud / Spring AI / Angular.

- **Partie 1** : micro-services (Discovery, Gateway, Customer, EBank), OpenFeign, Resilience4J, Swagger/Postman.
- **Partie 2** : Agent AI (Spring AI) + serveur MCP exposant les fonctionnalités métier, chatbot testable via REST, Telegram et Discord.
- **Partie 3** : Frontend Angular (`frontend-ebank`) pour consulter clients/comptes et discuter avec l'agent AI.

## Architecture

```text
Frontend Angular (:4200)
      |
      v
Gateway (:8888) --------------------> AI Agent (:8087, Spring AI + MCP Client)
   |        |                                      |
   |        |                                      | SSE MCP
   |        v                                      v
   |  customer-service (:8081) <---------- MCP Server (:8085, @Tool)
   |        ^
   |        | OpenFeign + Circuit Breaker
   +-- ebank-service (:8082)

Tous les micro-services s'enregistrent dans Eureka Discovery (:8761)
```

## Modules

| Module | Port | Rôle |
|---|---:|---|
| `discovery-service` | 8761 | Eureka Server |
| `gateway-service` | 8888 | Spring Cloud Gateway (routage statique + dynamique) |
| `customer-service` | 8081 | CRUD clients (H2) |
| `ebank-service` | 8082 | Comptes bancaires, OpenFeign + Resilience4J (H2) |
| `mcp-server` | 8085 | Serveur MCP (Spring AI) exposant les tools E-Bank |
| `ai-agent` | 8087 | Agent AI Spring AI (chat REST + Telegram + Discord) |
| `frontend-ebank` | 4200 | Frontend Angular |

## Démarrage (ordre recommandé)

1. `discovery-service`
2. `customer-service`
3. `ebank-service`
4. `gateway-service`
5. `mcp-server`
6. `ai-agent` (définir `OPENAI_API_KEY`)
7. frontend : `cd frontend-ebank && npm install && npm start`

### Commandes Maven (backend)

```bash
mvn clean install -DskipTests
cd discovery-service && mvn spring-boot:run
cd customer-service  && mvn spring-boot:run
cd ebank-service     && mvn spring-boot:run
cd gateway-service   && mvn spring-boot:run
cd mcp-server        && mvn spring-boot:run
cd ai-agent          && mvn spring-boot:run
```

## URLs utiles

- Eureka : http://localhost:8761
- Gateway clients : http://localhost:8888/customers
- Gateway comptes : http://localhost:8888/accounts
- Swagger customer : http://localhost:8081/swagger-ui.html
- Swagger ebank : http://localhost:8082/swagger-ui.html
- MCP server health : http://localhost:8085/actuator/health
- Agent AI (REST) : `POST http://localhost:8087/chat` body `{ "message": "..." }`
- Frontend Angular : http://localhost:4200

## Partie 2 — Agent AI / MCP

### Outils MCP exposés (`mcp-server`)
- `listCustomers`
- `getCustomerById`
- `listAccounts`
- `getAccountById`
- `getAccountsByCustomer`
- `createAccount`

### Agent AI (`ai-agent`)
- Utilise Spring AI `ChatClient` + MCP client (SSE vers `mcp-server`).
- Endpoints REST :
  - `POST /chat`
  - `GET /chat?message=...`
- Intégrations bot (optionnelles) :
  - Telegram : `TELEGRAM_BOT_ENABLED=true`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_BOT_USERNAME`
  - Discord : `DISCORD_BOT_ENABLED=true`, `DISCORD_BOT_TOKEN`

### Variables d'environnement importantes
- `OPENAI_API_KEY` : clé OpenAI (ne pas committer)
- `OPENAI_MODEL` (optionnel, défaut `gpt-4o-mini`)
- `MCP_SERVER_URL` (optionnel, défaut `http://localhost:8085`)

## Partie 3 — Frontend Angular

Le frontend (`frontend-ebank`) fournit :
- liste des clients
- liste des comptes bancaires
- interface de chat avec l'agent AI

Configuration API dans `frontend-ebank/src/environments/environment.ts`.

## Postman

- `postman/ebank-microservices.postman_collection.json` (Partie 1)
- `postman/ai-agent.postman_collection.json` (Partie 2)

## Rapport détaillé

Voir [RAPPORT.md](./RAPPORT.md).
