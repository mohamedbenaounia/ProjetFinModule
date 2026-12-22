# Rapport de projet — E-Bank Micro-services (Parties 1, 2 et 3)

## 1. Informations générales
- **Projet** : E-Bank — Architecture micro-services (travail individuel)
- **Étudiant** : Mohamed Benaounia
- **Dépôt GitHub** : https://github.com/mohamedbenaounia/ProjetFinModule
- **Chemin local du projet** : `C:\Users\Mohamed Benaounia\Documents\JEE\ProjetFinModule`
- **Branche** : `main`
- **Technologies** : Java 17, Spring Boot 3.5.7, Spring Cloud 2025.0.0, Spring AI 1.0.0, Angular 19, Bootstrap 5, H2, Maven

## 2. Objectif du projet
Réaliser une application bancaire basée sur une architecture micro-services, puis l’enrichir avec un Agent IA (Spring AI + MCP) et un frontend Angular.

Le travail est divisé en 3 parties :
- **Partie 1** : micro-services backend (Customer, EBank, Gateway, Discovery) + communication OpenFeign + Circuit Breaker + tests Swagger/Postman.
- **Partie 2** : Agent AI basé sur Spring AI, exposition des fonctionnalités via MCP, chatbot testable en REST / Telegram / Discord.
- **Partie 3** : Frontend Angular consommant les micro-services (et intégrant le chatbot).

## 3. Architecture globale

```text
[Frontend Angular :4200]
        |
        | (HTTP)
        v
[Gateway :8888] -----------------------> [AI Agent :8087] (Spring AI + MCP Client)
   |           |                                   |
   |           |                                   | MCP (SSE)
   |           |                                   v
   |           |                           [MCP Server :8085] (outils MCP)
   |           |                                   |
   |           |                      appelle la gateway / services
   |           v                                   |
   |    [customer-service :8081] <-----------------+
   |           ^
   |           |  OpenFeign (lb://CUSTOMER-SERVICE)
   |    [ebank-service :8082]
   |
   +------ Eureka Discovery :8761 (annuaire)
```

## 4. Partie 1 — Micro-services Backend (réalisée)

### 4.1 discovery-service (Eureka Server) — port 8761
- Rôle : annuaire des micro-services.
- Fichiers clés :
  - `discovery-service/src/main/java/ma/ebank/discovery/DiscoveryServiceApplication.java` (`@EnableEurekaServer`)
  - `discovery-service/src/main/resources/application.properties`
- Config importante : `eureka.client.register-with-eureka=false`, `fetch-registry=false`.

### 4.2 customer-service — port 8081
- Rôle : gestion CRUD des clients.
- Entité `Customer` (`id`, `firstName`, `lastName`, `email`).
- Repository JPA : `CustomerRepository`.
- Contrôleur REST `/customers` :
  - `GET /customers` (liste)
  - `GET /customers/{id}` (détail)
  - `POST /customers` (création)
  - `PUT /customers/{id}` (mise à jour)
  - `DELETE /customers/{id}` (suppression)
- Données de démo au démarrage (CommandLineRunner) : Hassan, Imane, Mohamed.
- Base H2 en mémoire : `jdbc:h2:mem:customers-db`.
- Swagger : `http://localhost:8081/swagger-ui.html`.

### 4.3 ebank-service — port 8082
- Rôle : gestion des comptes bancaires.
- Entité `BankAccount` : `accountId` (UUID), `balance`, `createdAt`, `currency`, `type`, `customerId`.
- Le client associé est stocké seulement par `customerId` ; l’objet `customer` est `@Transient` et rempli à la volée.
- Enum `AccountType` : `CURRENT_ACCOUNT`, `SAVING_ACCOUNT`.
- Contrôleur REST `/accounts` :
  - `GET /accounts`
  - `GET /accounts/{id}`
  - `GET /accounts/customer/{customerId}`
  - `POST /accounts`
- Données de démo : 2 comptes par client (courant + épargne).

### 4.4 Communication inter-services (OpenFeign)
- `CustomerRestClient` appelle `CUSTOMER-SERVICE` via Eureka (`lb://` / nom logique) :
  - `GET /customers/{id}`
  - `GET /customers`
- Aucun URL en dur : la résolution se fait par Eureka + Spring Cloud LoadBalancer.

### 4.5 Fault Tolerance (Resilience4J Circuit Breaker)
- Activé avec `spring.cloud.openfeign.circuitbreaker.enabled=true`.
- `CustomerRestClientFallbackFactory` fournit un client de repli (`Not available`) si customer-service est indisponible.
- `CircuitBreakerConfiguration` :
  - fenêtre de 10 appels
  - seuil d’échec 50% (min 5 appels)
  - état OPEN pendant 10s
  - 3 appels en HALF_OPEN
  - timeout 4s
- Résultat : même si customer-service tombe, `ebank-service` continue de répondre (fallback).

### 4.6 gateway-service (Spring Cloud Gateway) — port 8888
- Point d’entrée unique.
- Routes statiques :
  - `/customers/**` -> `lb://CUSTOMER-SERVICE`
  - `/accounts/**` -> `lb://EBANK-SERVICE`
- Discovery locator activé (routes dynamiques) :
  - `/customer-service/customers`
  - `/ebank-service/accounts`

### 4.7 Tests Partie 1
- Swagger UI (customer/ebank)
- Console H2 (customer/ebank)
- Postman : `postman/ebank-microservices.postman_collection.json`
- Test du circuit breaker : arrêter customer-service puis appeler `/accounts`.

## 5. Partie 2 — Agent AI Spring AI + MCP (réalisée)

### 5.1 mcp-server — port 8085
Nouveau module qui expose les fonctionnalités E-Bank comme **outils MCP** (Model Context Protocol).

- Dépendance : `spring-ai-starter-mcp-server-webmvc` (Spring AI 1.0.0).
- Endpoint SSE MCP : `/sse` (messages `/mcp/message`).
- Les outils appellent le backend via la gateway (`ebank.backend.base-url`, par défaut `http://localhost:8888`).

**Outils MCP exposés (`EbankMcpTools`) :**
- `listCustomers()` : lister les clients
- `getCustomerById(id)` : consulter un client
- `listAccounts()` : lister les comptes
- `getAccountById(id)` : consulter un compte
- `getAccountsByCustomer(customerId)` : comptes d’un client
- `createAccount(customerId, balance, currency, type)` : créer un compte

Fichiers clés :
- `mcp-server/src/main/java/ma/ebank/mcp/McpServerApplication.java`
- `mcp-server/src/main/java/ma/ebank/mcp/tools/EbankMcpTools.java`
- `mcp-server/src/main/java/ma/ebank/mcp/tools/McpToolConfig.java`
- `mcp-server/src/main/java/ma/ebank/mcp/tools/BackendClientConfig.java`
- `mcp-server/src/main/resources/application.properties`

### 5.2 ai-agent — port 8087
Nouveau module **Agent AI** basé sur Spring AI.

- Dépendances : `spring-ai-starter-model-openai`, `spring-ai-starter-mcp-client`, web, JDA (Discord), Telegram.
- Le `ChatClient` Spring AI est configuré avec :
  - un system prompt (assistant E-Bank)
  - les outils MCP récupérés depuis le `mcp-server` (connexion SSE)
- Le modèle OpenAI est configurable par variables d’environnement.

Fichiers clés :
- `ai-agent/src/main/java/ma/ebank/agent/service/AgentService.java` (ChatClient + MCP tools)
- `ai-agent/src/main/java/ma/ebank/agent/controller/ChatController.java` (API REST)
- `ai-agent/src/main/java/ma/ebank/agent/telegram/TelegramBotRunner.java` (bot Telegram)
- `ai-agent/src/main/java/ma/ebank/agent/discord/DiscordBotRunner.java` (bot Discord)
- `ai-agent/src/main/resources/application.properties`

### 5.3 Test du chatbot via REST
- `POST http://localhost:8087/chat`
  - body : `{ "message": "Donne moi la liste des clients" }`
- `GET http://localhost:8087/chat?message=...`
- Collection Postman : `postman/ai-agent.postman_collection.json`

Exemples de questions :
- "Donne moi la liste des clients"
- "Donne moi les informations du client 1"
- "Affiche la liste des comptes bancaires avec le nom du client"
- "Quels sont les comptes du client 2 ?"

### 5.4 Test du chatbot via Telegram
- Implémentation : `TelegramBotRunner` (long polling Telegram Bot API), activé par propriété.
- Variables d’environnement :
  - `TELEGRAM_BOT_ENABLED=true`
  - `TELEGRAM_BOT_TOKEN=<token_botfather>`
  - `TELEGRAM_BOT_USERNAME=<username_bot>`
- Le bot reçoit les messages Telegram, appelle `AgentService`, puis renvoie la réponse.

### 5.5 Test du chatbot via Discord
- Implémentation : `DiscordBotRunner` (JDA), activé par propriété.
- Variables d’environnement :
  - `DISCORD_BOT_ENABLED=true`
  - `DISCORD_BOT_TOKEN=<token_discord>`
- Le bot répond en DM ou quand il est mentionné dans un serveur.

### 5.6 Sécurité / clé API
- La clé OpenAI **ne doit pas être commitée** dans GitHub.
- Configuration prévue par variable d’environnement : `OPENAI_API_KEY`.
- La clé fournie dans l’espace Classroom doit être copiée localement dans une variable d’environnement (ou dans un fichier local non versionné), pas dans le code poussé.

## 6. Partie 3 — Frontend Angular (réalisée)

### 6.1 Module frontend
- Dossier : `frontend-ebank/`
- Stack : Angular 19 + Bootstrap 5 + Bootstrap Icons
- Le frontend appelle :
  - la **gateway** (`http://localhost:8888`) pour clients/comptes
  - l’**AI agent** (`http://localhost:8087`) pour le chat

### 6.2 Fonctionnalités UI
- Page **Clients** : affichage de la liste des clients (`/customers`)
- Page **Comptes** : affichage des comptes + client associé (`/accounts`)
- Page **Agent AI** : interface chat connectée à l’endpoint `/chat` de l’agent
- Navigation (navbar), styles Bootstrap, gestion d’erreurs de chargement

Fichiers clés :
- `frontend-ebank/src/app/services/customer.service.ts`
- `frontend-ebank/src/app/services/account.service.ts`
- `frontend-ebank/src/app/services/chat.service.ts`
- `frontend-ebank/src/app/components/customers/*`
- `frontend-ebank/src/app/components/accounts/*`
- `frontend-ebank/src/app/components/chat/*`
- `frontend-ebank/src/app/app-routing.module.ts`
- `frontend-ebank/src/environments/environment.ts`

### 6.3 Lancement du frontend
```bash
cd frontend-ebank
npm install
npm start
# puis ouvrir http://localhost:4200
```

## 7. Comment lancer tout le projet (ordre recommandé)

1. `discovery-service` (8761)
2. `customer-service` (8081)
3. `ebank-service` (8082)
4. `gateway-service` (8888)
5. `mcp-server` (8085)
6. `ai-agent` (8087) avec `OPENAI_API_KEY` définie
7. `frontend-ebank` (4200)

Vérifications :
- Eureka : http://localhost:8761
- Gateway clients : http://localhost:8888/customers
- Gateway comptes : http://localhost:8888/accounts
- MCP server health : http://localhost:8085/actuator/health
- Agent chat : http://localhost:8087/chat
- Frontend : http://localhost:4200

## 8. Ce que j’ai fait (résumé concret)
- Vérifié le projet existant (Partie 1) et confirmé qu’il était complet et déjà poussé sur GitHub.
- Ajouté la **Partie 2** :
  - module `mcp-server` (outils MCP exposant les fonctions clients/comptes)
  - module `ai-agent` (Spring AI + MCP client + endpoint REST chat)
  - intégration **Telegram** (polling bot)
  - intégration **Discord** (JDA)
  - collection Postman pour tester le chat agent
- Ajouté la **Partie 3** :
  - frontend Angular `frontend-ebank`
  - pages clients, comptes, chatbot
  - services HTTP vers gateway/agent
- Mis à jour la configuration Maven racine et le `.gitignore`.
- Organisé le travail en **plusieurs commits** (historique détaillé visible dans `git log`) pour que le professeur puisse suivre l’avancement.
- Poussé les modifications sur le dépôt GitHub.

## 9. Limites / remarques
- Le lien Google Classroom nécessite une authentification ; les consignes ont été lues depuis la page Classroom ouverte dans le navigateur.
- La Partie 3 du sujet est indiquée principalement par le lien vidéo (intitulé "Spring Cloud - Spring AI - MCP - Angular") ; le frontend Angular a été réalisé en cohérence avec ce scope.
- Les tests d’exécution complets (npm install / démarrage de tous les services en même temps) dépendent de l’environnement local (Maven/Node/ports). Le code et la structure sont en place.
- La clé OpenAI ne doit pas être publiée dans le repo public : utiliser `OPENAI_API_KEY`.
