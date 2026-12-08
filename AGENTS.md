# AGENTS.md — SIGE (Módulo Unificado de Reservas e Recursos — SEPA/UFRN)

## 1. Contexto e Objetivo
Este repositório implementa o MVP web do **Sistema Integrado de Gestão de Espaços (SIGE)** para o **Serviço de Psicologia Aplicada (SEPA)** da UFRN (agendamento e gestão de salas de atendimento e espaços coletivos).

- **Prazo e foco:** Entrega de um MVP funcional e estável na janela final até a metade de dezembro.
- **Princípio de execução:** Priorizar clareza, simplicidade e entregas incrementais que funcionem de ponta a ponta. Evitar over-engineering ou abstrações desnecessárias.
- **Fluxo básico:** Uma pessoa solicitante (`Requester`), como estagiário, extensionista, técnico ou docente, solicita um horário para uma sala. Em seguida, a recepção analisa a solicitação e decide se a aceita ou recusa antes da confirmação.

## 2. Escopo Estrito (In / Out)

### Dentro do escopo do MVP
- Cadastro e consulta de usuários com vínculo no SEPA (estagiários de 4º e 5º ano, extensionistas, técnicos e docentes) e salas categorizadas.
- Solicitação de horário por uma pessoa solicitante, com vínculo no SEPA, nome da pessoa atendida, sala, data e horário; a solicitação aguarda a decisão da recepção.
- Cancelamento de reservas e liberação imediata do horário.
- Validação de conflito de horário na mesma sala (impedindo sobreposição) e liberação imediata do horário ao cancelar.
- Controle manual de status de regularidade do usuário (`REGULAR` / `PENDENTE`), com suporte a liberação de exceção e registro de observação; usuários pendentes podem solicitar reservas, e a regularidade é analisada pela recepção na aprovação.
- Visão de ocupação/disponibilidade das salas e consulta rápida para a recepção (por responsável ou usuário atendido), respeitando o sigilo por perfil.

### Fora do escopo deste MVP (NÃO implementar agora)
- Controle físico de chaves (responsabilidade de outro grupo).
- Relatórios gerenciais, dashboards analíticos ou métricas consolidadas.
- Envio automático de e-mails, WhatsApp ou notificações externas.
- Cálculo automático de regularidade/pendências em sistemas externos.
- Regras avançadas de recorrência (semanal/quinzenal com encerramento por ciclo), prioridades complexas de salas coletivas ou fluxos detalhados de comparecimento.

## 3. Stack e Arquitetura
- **Stack:** Java, Spring Boot, Spring Web (REST), Spring Data JPA, migrações de banco (ex.: Flyway) e **PostgreSQL**.
- **Estilo arquitetural:** Arquitetura em camadas convencional do Spring, **substituindo `Service` genéricos por `UseCase`s** orientados a ações de negócio.

### Organização esperada de pacotes (adaptar ao pacote base do projeto)
- `controller/` (ou `web/`): Controllers REST e mapeamento HTTP; DTOs HTTP de requisição/resposta ficam em `controller/dto/`.
- `usecase/`: Casos de uso da aplicação (ex.: `CreateReservationUseCase`, `CancelReservationUseCase`, `UpdateRegularityStatusUseCase`, `SearchReservationsUseCase`). Cada classe deve representar uma operação de negócio clara.
- `domain/` (ou `model/`): Entidades, enums de status/vínculo e regras de domínio essenciais.
- `repository/`: Interfaces Spring Data JPA e consultas específicas.
- `exception/`: Exceções de domínio/aplicação e handler global (`@RestControllerAdvice`) com respostas de erro padronizadas.
- `config/`: Configurações do Spring, segurança/perfis e dados iniciais (seed) quando aplicável.

## 4. Regras de Código e Convenções
- **UseCases vs Services:** Prefira criar ou evoluir um `UseCase` específico em vez de adicionar métodos soltos em classes `*Service`. Mantenha transações (`@Transactional`) no nível adequado do caso de uso.
- **Validações e conflitos:** Valide campos obrigatórios e sobreposição de horários de forma explícita e determinística antes de persistir. A solicitação pode ser feita por solicitantes `PENDENTE`; na aprovação, exija status `REGULAR` ou exceção de regularidade liberada com observação válida.
- **Ciclo de vida de reservas:** Uma solicitação é criada como `PENDING`. A recepção pode aprová-la (`APPROVED`) ou recusá-la (`REJECTED`), com motivo opcional. Apenas reservas `APPROVED` ocupam a sala; as recusadas não ocupam horário. Uma solicitação pendente ou reserva aprovada pode ser cancelada (`CANCELED`), liberando o horário; o motivo do cancelamento é opcional. `REJECTED` e `CANCELED` são estados finais.
- **Solicitações de reserva:** Se `endTime` não for informado, use duração padrão de 50 minutos a partir de `startTime`; quando informado, valide que `startTime` seja anterior a `endTime`. Na solicitação, verifique conflitos somente contra reservas `APPROVED` da mesma sala e data com intervalo sobreposto; solicitações `PENDING` podem coexistir até a análise da recepção.
- **Aprovação de reservas:** Antes de aprovar, valide a regularidade do solicitante e verifique conflitos de intervalo na mesma sala/data contra reservas `APPROVED`, excluindo a própria solicitação da consulta.
- **Gestão de regularidade:** Use `MarkRequesterRegularUseCase` e `MarkRequesterPendingUseCase` para alterações feitas por `REGISTRAR`; `RECEPTIONIST` e `REGISTRAR` podem conceder exceção a solicitante `PENDENTE`, sempre com observação não vazia de até 500 caracteres. `markAsRegular()` e `markAsPending()` limpam eventual exceção e observação anteriores.
- **Autorização de regularidade:** `POST /api/requesters/{id}/regularity/regular` e `/pending` são exclusivos de `REGISTRAR`; `/api/requesters/{id}/regularity/exception` é permitido a `RECEPTIONIST` e `REGISTRAR`. Use DTOs HTTP em `controller.dto`, Commands em `usecase.command` e retorne `403` para perfil sem autorização.
- **Consulta de solicitantes:** `GET /api/requesters` é permitido a `RECEPTIONIST` e `REGISTRAR`, com filtros opcionais por nome/e-mail, regularidade e vínculo, ordenação determinística por nome e ID. Ambos os perfis podem receber `exceptionObservation`; `REQUESTER` não pode consultar esse endpoint.
- **Provisionamento de contas:** `ADMIN` pode criar somente contas `RECEPTIONIST` e `REGISTRAR` via `POST /api/admin/accounts`. O ADMIN inicial é criado idempotentemente apenas quando `INITIAL_ADMIN_EMAIL` e `INITIAL_ADMIN_PASSWORD` estão configurados; senhas são armazenadas com BCrypt e nunca retornadas em DTOs.
- **Salas:** As categorias válidas são `INFANTIL`, `ADULTA` e `COLETIVA`. Nomes de sala são únicos ignorando caixa e espaços nas extremidades, garantidos por consulta de aplicação e índice único no banco. Somente `RECEPTIONIST` cria salas via `POST /api/rooms`; todos os perfis autenticados podem listar salas via `GET /api/rooms`.
- **Entidades de domínio:** Toda entidade mantém construtor padrão `protected` para o JPA e usa construtor de criação privado com fábrica estática semântica (por exemplo, `Reservation.request(...)`, `Requester.create(...)`, `Room.create(...)`). As fábricas validam obrigatoriedades e invariantes, lançando exceções claras de `exception/`; não exponha setters genéricos.
- **Comportamento de domínio:** Alterações são métodos semânticos e validados na própria entidade. Regularidade de solicitantes usa `markAsPending()`, `markAsRegular()` e `grantException(observation)` (observação obrigatória); reservas usam `approve()`, `reject(reason)` e `cancel(reason)`. Use tipos primitivos e enums quando bastarem, sem criar Value Objects ou interfaces sem necessidade.
- **DTOs e entidades:** Não exponha entidades JPA diretamente nos endpoints quando houver necessidade de controle de campos ou sigilo por perfil.
- **DTOs HTTP e Commands:** Novos DTOs HTTP (`*Request` / `*Response`) devem ficar em `controller/dto/`. Commands usados pelos UseCases ficam em `usecase/command/`, sem anotações HTTP ou de serialização.
- **Escopo cirúrgico:** Altere apenas os arquivos necessários para a tarefa solicitada. Não faça refatorações amplas ou mudanças em código não relacionado sem pedir antes.

## 5. Comandos Comuns
Ajuste conforme o gerenciador de build do repositório (Maven ou Gradle):
- Rodar aplicação: `./mvnw spring-boot:run` (ou `./gradlew bootRun`)
- Rodar testes: `./mvnw test` (ou `./gradlew test`)
- Build / empacotamento: `./mvnw clean package -DskipTests` (ou `./gradlew build -x test`)

## 6. Diretrizes para o Agente (Aider)
- Antes de propor ou aplicar mudanças grandes, inspecione os arquivos relevantes já existentes no repositório para seguir os padrões atuais do time.
- **Não** altere migrações de banco já aplicadas, configurações de deploy/ambiente ou dependências externas sem avisar e pedir confirmação.
- Se uma tarefa envolver regra de negócio ambígua ou fora do escopo do MVP, aponte isso claramente antes de implementar.
- Ao concluir uma alteração, resuma o que foi modificado, quais regras/cenários foram cobertos e como testar.