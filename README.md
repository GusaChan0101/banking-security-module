[English](#english) | [Português](#português)

---

<a name="english"></a>

# Secured Banking

Desktop banking security module built with Java 17 and JavaFX. Covers authentication, symmetric encryption, and tamper-evident audit logging.

## Tech stack

| Layer | Technology |
|---|---|
| UI | JavaFX 21 |
| Database | PostgreSQL + HikariCP |
| Password hashing | BCrypt (cost 12) |
| Data encryption | AES-256-GCM |
| Logging | SLF4J + Logback |
| Tests | JUnit 5 |

## Features

- Login with BCrypt password hashing
- Account lockout after 5 failed attempts (30 min)
- AES-256-GCM encryption for sensitive data (unique IV per record)
- Master key persisted separately from the database (`~/.secured/master.key`)
- Full audit log persisted to PostgreSQL
- HikariCP connection pool
- Config via `.env` — no hardcoded credentials

## Architecture

```
LoginController
DashboardController
      │
      ▼
  AuthService ──── CryptoService (AES-256-GCM, BCrypt)
      │
      ▼
  UserDAO / AuditLogDAO
      │
      ▼
  PostgreSQL (HikariCP pool)
```

## Setup

**Requirements:** Java 17+, Maven 3.8+, PostgreSQL 14+

```bash
# 1. Create the database
psql -U postgres -c "CREATE DATABASE secured_banking;"

# 2. Configure credentials
cp .env.example .env
# edit .env with your DB user and password

# 3. Run
mvn javafx:run
```

On first run, tables are created automatically and a default admin is seeded:

```
username: admin
password: Admin@123
```

## Tests

```bash
mvn test
```

Tests cover `CryptoService` (encrypt/decrypt roundtrip, IV uniqueness, BCrypt) and `AuditLog` model formatting. No database required to run the test suite.

## Security notes

- BCrypt silently truncates passwords beyond 72 **bytes** — the limit is checked in UTF-8 bytes (not `String.length()`), so multibyte passwords are never truncated unnoticed
- Login against a non-existent user still runs a throwaway BCrypt hash, so response time is identical with or without the user — this defeats username enumeration by timing analysis
- Each `encrypt()` call generates a fresh 96-bit IV, so identical plaintexts produce different ciphertexts
- The master AES key (`~/.secured/master.key`) is generated on first run and never stored in the database or committed to version control. On POSIX systems the key file is `chmod 600` and its folder `700` (owner-only); its length is validated on load
- A Maven Wrapper (`./mvnw`) is included, so the project builds without a system-wide Maven install

---

<a name="português"></a>

# Secured Banking

Módulo de segurança bancária desktop desenvolvido com Java 17 e JavaFX. Cobre autenticação, criptografia simétrica e log de auditoria.

## Stack

| Camada | Tecnologia |
|---|---|
| Interface | JavaFX 21 |
| Banco de dados | PostgreSQL + HikariCP |
| Hash de senhas | BCrypt (custo 12) |
| Criptografia de dados | AES-256-GCM |
| Logging | SLF4J + Logback |
| Testes | JUnit 5 |

## Funcionalidades

- Login com hash de senha via BCrypt
- Bloqueio de conta após 5 tentativas inválidas (30 min)
- Criptografia AES-256-GCM para dados sensíveis (IV único por registro)
- Chave mestra armazenada separadamente do banco (`~/.secured/master.key`)
- Log de auditoria completo persistido no PostgreSQL
- Pool de conexões com HikariCP
- Configuração via `.env` — sem credenciais hardcoded

## Arquitetura

```
LoginController
DashboardController
      │
      ▼
  AuthService ──── CryptoService (AES-256-GCM, BCrypt)
      │
      ▼
  UserDAO / AuditLogDAO
      │
      ▼
  PostgreSQL (pool HikariCP)
```

## Como rodar

**Requisitos:** Java 17+, Maven 3.8+, PostgreSQL 14+

```bash
# 1. Crie o banco de dados
psql -U postgres -c "CREATE DATABASE secured_banking;"

# 2. Configure as credenciais
cp .env.example .env
# edite o .env com seu usuário e senha do PostgreSQL

# 3. Execute
mvn javafx:run
```

Na primeira execução as tabelas são criadas automaticamente e um admin padrão é gerado:

```
usuário: admin
senha:   Admin@123
```

## Testes

```bash
mvn test
```

Os testes cobrem `CryptoService` (roundtrip de criptografia, unicidade do IV, BCrypt) e a formatação do modelo `AuditLog`. Nenhum banco de dados é necessário para rodar a suíte.

## Notas de segurança

- O BCrypt trunca silenciosamente senhas acima de 72 **bytes** — o limite é verificado em bytes UTF-8 (não em `String.length()`), então senhas com caracteres multibyte nunca são truncadas sem aviso
- Login com usuário inexistente ainda executa um hash BCrypt descartável, deixando o tempo de resposta idêntico com ou sem usuário — isso frustra a enumeração de contas por análise de tempo
- Cada chamada a `encrypt()` gera um IV de 96 bits aleatório, garantindo que textos idênticos produzam cifras diferentes
- A chave AES mestra (`~/.secured/master.key`) é gerada na primeira execução e nunca é armazenada no banco ou commitada no repositório. Em sistemas POSIX o arquivo recebe `chmod 600` e a pasta `700` (apenas o dono); o tamanho da chave é validado ao carregar
- Um Maven Wrapper (`./mvnw`) está incluído, então o projeto compila sem precisar de um Maven instalado globalmente

## Licenca

MIT. Veja [LICENSE](LICENSE).
