# Ultimate Tic-Tac-Toe – Distributed Game Server

[![Tests](https://github.com/msuleimann/ultimate-tic-tac-toe/actions/workflows/tests.yml/badge.svg)](https://github.com/msuleimann/ultimate-tic-tac-toe/actions/workflows/tests.yml)

A multiplayer Tic-Tac-Toe game server built with **Spring Boot**. Two players on separate instances play against each other in real time; game state is synchronised over **WebSockets** and stored in **PostgreSQL**, with **Redis** used for fast shared state.

Team project for the course *Verteilte Systeme* (Distributed Systems), winter semester 2024/25, at **htw saar**.

## Features

- User registration, login and logout (passwords hashed with BCrypt)
- Invite another player and accept or decline invitations
- Real-time moves and game-state synchronisation via WebSocket
- Move validation, turn handling and win/draw detection
- Player statistics (wins, losses, draws)
- Interactive console client (JLine)
- 69 unit tests for the services (JUnit, Mockito), run on every push with GitHub Actions

## Tech stack

| Area | Technologies |
|------|--------------|
| Language | Java 21 |
| Framework | Spring Boot 3.2 (Web, Data JPA, WebSocket, Data Redis) |
| Database | PostgreSQL |
| Messaging / cache | Redis, MQTT (Eclipse Paho) |
| Build & test | Maven, JUnit |
| Other | Lombok, Jackson, JLine |

## Architecture

```
Tic-Tac-Toe/src/main/java/org/example
├── controller   REST endpoints (/api/users, /api/games)
├── service      game logic: board, moves, turns, invitations, statistics
├── repository   Spring Data JPA repositories
├── model        JPA entities: User, Game, Move, Invitation
├── dto          data transfer objects
├── config       WebSocket, database and application configuration
└── events       application events
```

UML diagrams (class, component, package, sequence, deployment and activity diagrams) are in [`Design/`](Design), with PDF exports in [`Design/PDFs/`](Design/PDFs).

### REST API (excerpt)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/users/register` | Register a new user |
| POST | `/api/users/login` | Log in |
| POST | `/api/users/logout` | Log out |
| GET | `/api/users/{userId}/statistics` | Player statistics |
| POST | `/api/users/{userId}/invite` | Invite another player |
| POST | `/api/users/invitations/respond` | Accept or decline an invitation |
| POST | `/api/games/start` | Start a game |

## Getting started

Requirements: Java 21, Maven, PostgreSQL and Redis running locally.

```bash
# 1. Create the database
createdb tictactoe

# 2. Adjust the connection settings if needed
#    Tic-Tac-Toe/src/main/resources/application.properties

# 3. Build
cd Tic-Tac-Toe
mvn clean install

# 4. Start two players in two terminals
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8080 --playerType=player1"
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081 --playerType=player2"
```

A detailed setup guide is in [`docs/SETUP.md`](docs/SETUP.md).

## Team

Developed as a team of five students at htw saar.

**My contribution (Ata Suleiman):** DTO, model and repository layer, Javadoc documentation of the modules, and unit tests for the services.
