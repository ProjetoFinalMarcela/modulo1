# Módulo 1 – API de Pessoas com Graylog e SonarQube

Este repositório implementa o **Módulo 1** do projeto final, com uma API REST de **Pessoa** utilizando:

- **Spring Boot 3.3.5** (Java 21)
- **PostgreSQL** como banco de dados
- **Graylog + OpenSearch + MongoDB** para observabilidade de logs
- **SonarQube** para análise de qualidade de código
- Arquitetura em **dois módulos** (`domain` e `spring`), organizada seguindo princípios de **Clean Architecture** e **SOLID**

O objetivo é atender aos requisitos do enunciado:

- CRUD completo de Pessoa (criar, listar, atualizar, inativar).
- Retorno **paginado com 10 itens por página**.
- Listagem retornando **apenas pessoas com `active = true`**.
- Uso de banco relacional (PostgreSQL).
- Integração com **Graylog** e **SonarQube** via Docker Compose.

---

## 1. Visão Geral da Arquitetura

A solução foi dividida em dois módulos Maven:

- `domain/` – Módulo de **domínio** (modelo de dados da entidade Pessoa).
- `spring/` – Módulo **Spring Boot** (API REST, serviços, repositórios e integrações).

Estrutura principal:

```text
project-final-mod1
├── domain
│   └── src/main/java/com/projectfinal/mod1/domain/Person.java
└── spring
    ├── src/main/java/com/projectfinal/mod1/ProjectFinalMod1Application.java
    ├── api/PersonController.java
    ├── application/dto/PersonRequest.java
    ├── application/dto/PersonResponse.java
    ├── application/service/PersonService.java
    ├── infrastructure/exception/PersonNotFoundException.java
    └── infrastructure/repository/PersonRepository.java
````

### 1.1 Clean Architecture e separação de camadas

Apesar de ser um módulo simples, o projeto foi estruturado inspirando-se em **Clean Architecture**, com separação clara entre:

* **Domínio (`domain`)**

  * Contém apenas a entidade `Person`, com anotações JPA e regras de persistência associadas ao modelo.
  * Não conhece detalhes de transporte HTTP, controladores ou detalhes de infraestrutura.

* **Aplicação / API (`spring`)**

  * `api/` expõe os endpoints REST (`PersonController`).
  * `application/` concentra DTOs e o `PersonService`, responsável pela orquestração das regras de negócio (paginação, filtro de ativos, criação, atualização, inativação).
  * `infrastructure/` contém o repositório JPA (`PersonRepository`) e a exceção específica de infraestrutura (`PersonNotFoundException`).

Essa separação reduz acoplamento entre infraestrutura e domínio e facilita a evolução do projeto (por exemplo, troca de banco de dados ou exposição da mesma lógica por outro protocolo).

### 1.2 Princípios SOLID na implementação

Alguns pontos onde os princípios **SOLID** foram considerados:

* **S – Single Responsibility Principle (SRP)**

  * `PersonService` tem responsabilidade única sobre as operações de negócio de Pessoa (listar, criar, atualizar, inativar).
  * `PersonController` apenas recebe requisições HTTP, delega para o serviço e retorna a resposta.
  * `PersonRepository` foca exclusivamente no acesso a dados.

* **O – Open/Closed Principle (OCP)**

  * Novas regras de listagem (por exemplo, filtros adicionais) podem ser adicionadas estendendo o serviço ou criando novos métodos no repositório, sem alterar o comportamento básico já existente.

* **L – Liskov Substitution Principle (LSP)**

  * O uso de `JpaRepository` e interfaces segue o padrão do Spring Data, permitindo que implementações concretas sejam substituídas mantendo o contrato.

* **I – Interface Segregation Principle (ISP)**

  * O repositório utiliza apenas uma interface especializada (`PersonRepository`), sem obrigar a aplicação a depender de métodos desnecessários além dos expostos por `JpaRepository`.

* **D – Dependency Inversion Principle (DIP)**

  * O `PersonService` depende da abstração `PersonRepository` (interface), não de uma implementação específica, o que facilita testes e troca de infraestrutura caso necessário.

---

## 2. Módulo `domain`

`domain/` concentra o modelo de domínio:

* `Person.java`
  Entidade JPA que representa a tabela `persons`:

```java
@Entity
@Table(name = "persons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "active", nullable = false)
    private boolean active;
}
```

Essa modelagem suporta:

* Controle de **pessoas ativas/inativas** via campo `active`.
* Persistência da data de nascimento (`birthDate`), utilizada nas validações de entrada na camada de aplicação.

---

## 3. Módulo `spring`

`spring/` contém toda a aplicação Spring Boot:

* `ProjectFinalMod1Application`
  Classe principal que inicializa o contexto Spring.

* `api/PersonController`
  Exposição dos endpoints REST da API `/api/v1/people`.

* `application/dto`

  * `PersonRequest` – DTO de entrada para criação/atualização:

    * `fullName` obrigatório e não vazio.
    * `birthDate` obrigatória e no passado.
  * `PersonResponse` – DTO de saída retornado pela API.

* `application/service/PersonService`

  * Implementa as regras de negócio:

    * Paginação fixa de 10 registros por página.
    * Filtro apenas de registros com `active = true`.
    * Criação de pessoas sempre com `active = true`.
    * “Delete” lógico, marcando `active = false`.

* `infrastructure/repository/PersonRepository`

  * Extende `JpaRepository<Person, Long>`.
  * Fornece o método `findByActiveTrue(Pageable pageable)` para a listagem filtrada.

* `infrastructure/exception/PersonNotFoundException`

  * Exceção lançada quando o `id` informado não existe.

---

## 4. Endpoints da API

A API expõe os seguintes endpoints sob o contexto `/api/v1/people`:

| Método | URL                   | Descrição                                      |
| ------ | --------------------- | ---------------------------------------------- |
| GET    | `/api/v1/people`      | Lista pessoas ativas paginadas (10 por página) |
| POST   | `/api/v1/people`      | Cria uma nova pessoa                           |
| PUT    | `/api/v1/people/{id}` | Atualiza os dados de uma pessoa                |
| DELETE | `/api/v1/people/{id}` | Inativa uma pessoa (`active = false`)          |

### 4.1 Listar pessoas ativas (paginado)

```http
GET /api/v1/people?page=0
```

* Parâmetros:

  * `page` (opcional, padrão = 0): índice da página.
* Regra:

  * Sempre retorna **10 itens por página** (`PageRequest.of(page, 10, Sort.by("id").ascending())`).
  * Somente registros com `active = true`.

Exemplo de resposta:

```json
{
  "content": [
    {
      "id": 1,
      "fullName": "João da Silva",
      "birthDate": "1990-05-10",
      "active": true
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10
  },
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

### 4.2 Criar pessoa

```http
POST /api/v1/people
Content-Type: application/json
```

Body:

```json
{
  "fullName": "Maria Souza",
  "birthDate": "1988-03-20"
}
```

Validações (via `PersonRequest`):

* `fullName` – obrigatório (`@NotBlank`).
* `birthDate` – obrigatório (`@NotNull`) e precisa estar no passado (`@Past`).

Resposta:

```json
{
  "id": 1,
  "fullName": "Maria Souza",
  "birthDate": "1988-03-20",
  "active": true
}
```

### 4.3 Atualizar pessoa

```http
PUT /api/v1/people/{id}
Content-Type: application/json
```

Body:

```json
{
  "fullName": "Maria Souza de Oliveira",
  "birthDate": "1988-03-20"
}
```

* Se o `id` não existir, lança `PersonNotFoundException`.

### 4.4 Inativar pessoa (delete lógico)

```http
DELETE /api/v1/people/{id}
```

* Marca a pessoa como inativa: `active = false`.
* Retorna `204 No Content`.
* A pessoa inativada não aparece mais na listagem de `/api/v1/people`.

---

## 5. Docker Compose e Infraestrutura

O arquivo `docker-compose.yml` na raiz sobe todo o ambiente:

Serviços principais:

* `pf_mod1_postgres` – Banco PostgreSQL (porta host `5435`).
* `pf_mod1_mongo` – Banco MongoDB usado pelo Graylog.
* `pf_mod1_opensearch` – Backend de busca do Graylog.
* `pf_mod1_graylog` – Interface de logs do Graylog (porta `9000`).
* `pf_mod1_sonarqube` – SonarQube (porta `9001`).
* `pf_mod1_app` – Aplicação Spring Boot do módulo 1 (porta `8081`).

Subir tudo:

```bash
docker compose up -d --build
```

URLs principais:

* API: `http://localhost:8081/api/v1/people`
* Graylog: `http://localhost:9000/`
* SonarQube: `http://localhost:9001/`

---

## 6. Configuração de Banco de Dados

Arquivo: `spring/src/main/resources/application.yml`

```yaml
server:
  port: 8081

spring:
  datasource:
    url: jdbc:postgresql://pf_mod1_postgres:5432/project_final_mod1
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        format_sql: true

logging:
  level:
    root: INFO
```

---

## 7. Integração com Graylog

### 7.1 Variáveis de ambiente

No `docker-compose.yml`:

```yaml
pf_mod1_app:
  environment:
    SPRING_DATASOURCE_URL: jdbc:postgresql://pf_mod1_postgres:5432/project_final_mod1
    SPRING_DATASOURCE_USERNAME: postgres
    SPRING_DATASOURCE_PASSWORD: postgres
    GRAYLOG_HOST: pf_mod1_graylog
    GRAYLOG_PORT: 12201
```

No `application.yml`:

```yaml
graylog:
  host: ${GRAYLOG_HOST:pf_mod1_graylog}
  port: ${GRAYLOG_PORT:12201}
```

### 7.2 Logback com GELF

Arquivo: `spring/src/main/resources/logback-spring.xml` utiliza o appender `GelfLogbackAppender` para enviar logs ao Graylog:

```xml
<appender name="GELF" class="biz.paluch.logging.gelf.logback.GelfLogbackAppender">
    <host>${GRAYLOG_HOST}</host>
    <port>${GRAYLOG_PORT}</port>
    <version>1.1</version>
    <facility>project-final-mod1</facility>

    <extractStackTrace>true</extractStackTrace>
    <filterStackTrace>true</filterStackTrace>
    <timestampPattern>yyyy-MM-dd HH:mm:ss,SSS</timestampPattern>
    <maximumMessageSize>8192</maximumMessageSize>

    <additionalFields>app=mod1-spring,env=dev</additionalFields>
</appender>

<root level="INFO">
    <appender-ref ref="GELF"/>
</root>
```

---

## 8. Integração com SonarQube

Arquivo: `sonar-project.properties`:

```properties
sonar.projectKey=project-final-mod1
sonar.projectName=project-final-mod1
sonar.projectVersion=1.0

sonar.sourceEncoding=UTF-8

sonar.sources=spring/src/main/java
sonar.tests=spring/src/test/java
sonar.language=java

sonar.host.url=http://localhost:9001
sonar.login=TOKEN_AQUI
```

Passos:

1. Subir o SonarQube pelo `docker-compose.yml`.
2. Acessar `http://localhost:9001` e criar um token de projeto.
3. Substituir `TOKEN_AQUI` pelo token gerado.
4. Rodar o scanner apontando para a raiz do projeto.

---

## 9. Como Testar a API

Com o ambiente Docker rodando:

### 9.1 Criar pessoa

```bash
curl -X POST http://localhost:8081/api/v1/people \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Ana Paula",
    "birthDate": "1995-01-15"
  }'
```

### 9.2 Listar pessoas ativas (página 0)

```bash
curl "http://localhost:8081/api/v1/people?page=0"
```

### 9.3 Atualizar pessoa

```bash
curl -X PUT http://localhost:8081/api/v1/people/1 \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Ana Paula Silva",
    "birthDate": "1995-01-15"
  }'
```

### 9.4 Inativar pessoa

```bash
curl -X DELETE http://localhost:8081/api/v1/people/1
```

---

