# SIGE — SEPA/UFRN

MVP de API REST para solicitar e gerenciar reservas de salas do Serviço de Psicologia Aplicada (SEPA) da UFRN. O fluxo de uma `Reservation` começa em `PENDING` e pode ser aprovada (`APPROVED`), recusada (`REJECTED`) ou cancelada (`CANCELED`) conforme as transições permitidas.

## Escopo e regras implementadas

- Solicitações sem `endTime` recebem duração padrão de 50 minutos; quando informado, o horário final deve ser posterior ao inicial.
- Solicitantes com regularidade `PENDENTE` podem solicitar reservas. Para aprovar, o solicitante deve estar `REGULAR` ou ter uma exceção liberada com observação.
- Na solicitação e na aprovação, conflitos são verificados por sala, data e sobreposição de intervalo somente contra reservas `APPROVED`. Solicitações pendentes podem coexistir; reservas canceladas ou recusadas não ocupam horário.
- Reservas podem ser canceladas enquanto `PENDING` ou `APPROVED`. `REJECTED` e `CANCELED` são estados finais.
- `Reservation` usa `@Version` para optimistic locking; uma atualização concorrente retorna `409 Conflict`.
- A autenticação usa JWT stateless; solicitações e consultas próprias derivam o solicitante do token. A recepção tem acesso às consultas gerais e decisões.
- O `ADMIN` inicial é criado idempotentemente quando `INITIAL_ADMIN_EMAIL` e `INITIAL_ADMIN_PASSWORD` estão configurados; `ADMIN` pode provisionar contas `RECEPTIONIST` e `REGISTRAR`.
- `exceptionObservation` é retornada somente nas respostas destinadas à recepção; disponibilidade informa apenas os intervalos conflitantes.
- Salas usam as categorias `INFANTIL`, `ADULTA` ou `COLETIVA`; a recepção pode cadastrar e qualquer usuário autenticado pode listar.
- O nome da sala é único sem diferenciar maiúsculas/minúsculas e ignorando espaços no início/fim.

O escopo HTTP atual inclui autenticação, solicitações, decisões da recepção, cancelamento, consulta de reservas e disponibilidade. Ainda não há endpoints HTTP de consulta de solicitantes ou salas.

## Stack e arquitetura

- Java 21 e Spring Boot 4.2.0.
- PostgreSQL 17 (`postgres:17-alpine` no Compose), Spring Data JPA e Flyway.
- Docker Compose para execução local; Testcontainers 2.0.5 com PostgreSQL para testes de integração.
- Maven Wrapper (`./mvnw`).

A aplicação segue arquitetura em camadas: `domain` contém entidades ricas e regras de estado; `repository` acessa os dados; `usecase` implementa operações de negócio; `controller` mapeia HTTP e `controller.dto` contém os DTOs; `exception` padroniza os erros. Os UseCases coordenam persistência e transações sem uma camada genérica de Services.

## Executar localmente

Copie o exemplo de variáveis e suba a aplicação e o banco:

```bash
cp .env.example .env
docker compose up --build
```

O Compose sobe os serviços `postgres` e `app`. Por padrão, a API fica em `http://localhost:8080` e o PostgreSQL em `localhost:5432`. O banco usa o volume persistente `postgres_data`; a aplicação aguarda o healthcheck do PostgreSQL antes de iniciar. Para parar os serviços, use `docker compose down`.

Também é possível iniciar somente o banco em Docker e executar a aplicação pelo Maven:

```bash
cp .env.example .env
docker compose up -d postgres
./mvnw spring-boot:run
```

O Spring importa o `.env`, aplica a migration Flyway e valida o schema com Hibernate (`ddl-auto: validate`).

Variáveis presentes em `.env.example`:

| Variável | Finalidade | Exemplo |
|---|---|---|
| `DB_HOST` | Host do PostgreSQL | `localhost` |
| `DB_PORT` | Porta publicada do PostgreSQL | `5432` |
| `DB_NAME` | Nome do banco | `sige_sepa` |
| `DB_USER` | Usuário do banco | `sige_sepa` |
| `DB_PASSWORD` | Senha local de desenvolvimento | Definida no arquivo de exemplo; altere fora do ambiente local |
| `APP_PORT` | Porta publicada da API | `8080` |
| `JWT_SECRET` | Segredo local de assinatura dos tokens | Exemplo de desenvolvimento; substitua em ambientes reais |
| `JWT_EXPIRATION_SECONDS` | Validade do token em segundos | `3600` |
| `INITIAL_ADMIN_EMAIL` | E-mail opcional da conta `ADMIN` inicial | Vazio desabilita o provisionamento |
| `INITIAL_ADMIN_PASSWORD` | Senha da conta `ADMIN` inicial | Vazio desabilita o provisionamento; defina um valor forte e mantenha-o privado |

No serviço `app` do Compose, `DB_HOST` é definido como `postgres` e `DB_PORT` como a porta interna `5432`.

## Primeiro uso

Para provisionar o administrador inicial, preencha `INITIAL_ADMIN_EMAIL` e `INITIAL_ADMIN_PASSWORD` no `.env` antes de iniciar a aplicação. O seed cria uma conta `ADMIN` com senha protegida por BCrypt somente quando ainda não existe uma conta com esse e-mail; reiniciar a aplicação não cria duplicatas nem altera a conta existente. Deixe ambas as variáveis vazias para desativar o seed.

Faça login usando o mesmo e-mail e senha configurados. O DTO de login recebe `email` e `password`; copie o valor de `token` da resposta:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"<INITIAL_ADMIN_EMAIL>","password":"<INITIAL_ADMIN_PASSWORD>"}'
```

Use esse JWT como `Bearer` para criar contas de equipe. O DTO recebe `email`, `password` (mínimo de 8 caracteres) e `role`, que deve ser `RECEPTIONIST` ou `REGISTRAR`. Substitua `<JWT_DO_ADMIN>` e as senhas de exemplo por valores reais:

```bash
curl -X POST http://localhost:8080/api/admin/accounts \
  -H 'Authorization: Bearer <JWT_DO_ADMIN>' \
  -H 'Content-Type: application/json' \
  -d '{"email":"recepcao@example.com","password":"<SENHA_FORTE>","role":"RECEPTIONIST"}'

curl -X POST http://localhost:8080/api/admin/accounts \
  -H 'Authorization: Bearer <JWT_DO_ADMIN>' \
  -H 'Content-Type: application/json' \
  -d '{"email":"registro@example.com","password":"<SENHA_FORTE>","role":"REGISTRAR"}'
```

Solicitantes podem se autocadastrar sem conta `ADMIN` por `POST /api/auth/register`, informando `fullName`, `email`, `password` e `affiliation` (por exemplo, `DOCENTE`).

## Testes

Testes unitários de entidades, UseCases e handler:

```bash
./mvnw -Dtest='RequesterTest,RoomTest,ReservationTest,*UseCaseTest,GlobalExceptionHandlerTest' test
```

Testes de integração REST com PostgreSQL real e migrations Flyway:

```bash
./mvnw -Dtest='AuthFlowIntegrationTest,ReservationFlowIntegrationTest' test
```

Os testes de integração usam Testcontainers e requerem Docker ativo. Para executar toda a suíte, incluindo o teste de contexto da aplicação, deixe o PostgreSQL disponível conforme o `.env` e execute `./mvnw test`.

## Endpoints disponíveis

| Método | Rota | Propósito | Principais status |
|---|---|---|---|
| `POST` | `/api/auth/register` | Autocadastra um solicitante. | `201`, `400`, `409` |
| `POST` | `/api/auth/login` | Autentica e retorna JWT. | `200`, `400`, `401` |
| `POST` | `/api/admin/accounts` | Cria conta de `RECEPTIONIST` ou `REGISTRAR`; exclusivo de `ADMIN`. | `201`, `400`, `401`, `403`, `409` |
| `GET` | `/api/reservations` | Lista reservas com filtros opcionais `date`, `roomId`, `status`, `requesterName` (nome parcial/case-insensitive) e `attendedPerson` (nome parcial/case-insensitive); exclusivo de `RECEPTIONIST`. | `200`, `400`, `401`, `403` |
| `GET` | `/api/reservations/my` | Lista reservas do solicitante autenticado; filtros opcionais `date`, `roomId` e `status`. | `200`, `400`, `401`, `403` |
| `POST` | `/api/reservations/request` | Solicita reserva; o solicitante vem do JWT. Corpo: `attendedPerson`, `roomId`, `date`, `startTime` e `endTime` opcional. | `201`, `400`, `401`, `403`, `404`, `409` |
| `POST` | `/api/reservations/{id}/approve` | Aprova solicitação pendente; exclusivo da recepção. | `200`, `400`, `401`, `403`, `404`, `409` |
| `POST` | `/api/reservations/{id}/reject` | Recusa solicitação pendente; exclusivo da recepção, com motivo opcional. | `200`, `400`, `401`, `403`, `404`, `409` |
| `POST` | `/api/reservations/{id}/cancel` | Cancela reserva; recepção pode cancelar qualquer reserva e solicitante somente a própria. | `200`, `400`, `401`, `403`, `404`, `409` |
| `GET` | `/api/rooms/{roomId}/availability` | Consulta disponibilidade com `date`, `startTime` e `endTime` opcional; acessível a solicitante e recepção, sem detalhes de terceiros. | `200`, `400`, `401`, `403`, `404` |
| `POST` | `/api/rooms` | Cria sala com `name` e `category` (`INFANTIL`, `ADULTA` ou `COLETIVA`); exclusivo de `RECEPTIONIST`. | `201`, `400`, `401`, `403` |
| `GET` | `/api/rooms` | Lista salas ordenadas por nome; acessível a qualquer usuário autenticado. | `200`, `401` |
| `POST` | `/api/requesters/{id}/regularity/regular` | Marca solicitante como regular; exclusivo de `REGISTRAR`. | `200`, `401`, `403`, `404` |
| `POST` | `/api/requesters/{id}/regularity/pending` | Marca solicitante como pendente; exclusivo de `REGISTRAR`. | `200`, `401`, `403`, `404` |
| `POST` | `/api/requesters/{id}/regularity/exception` | Concede exceção com observação; permitido a `RECEPTIONIST` e `REGISTRAR`, somente para solicitante pendente. | `200`, `400`, `401`, `403`, `404`, `409` |
| `GET` | `/api/requesters` | Lista solicitantes para `RECEPTIONIST` e `REGISTRAR`; filtros opcionais `search` (nome/e-mail), `regularityStatus` e `affiliation`. A observação da exceção é visível a ambos e sigilosa para `REQUESTER`. | `200`, `401`, `403` |

As rotas protegidas exigem `Authorization: Bearer <JWT>`. Datas usam `YYYY-MM-DD`; horários nos parâmetros de disponibilidade usam `HH:mm`. Erros de validação retornam `400`, credenciais inválidas `401`, acesso negado `403`, recursos inexistentes `404` e conflitos de reserva, transição inválida ou atualização concorrente `409`.
