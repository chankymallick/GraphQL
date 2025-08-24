# GraphQL for Spring MVC (non-Boot) — End‑to‑End Tutorial

This tutorial explains the minimal GraphQL integration added to this non‑Boot Spring MVC app: what files were added, how requests flow through the system, how to query it, and how to extend it.

## Quick start

- Build and deploy the WAR to your servlet container (e.g., Tomcat).
- Seed the demo table in SQL Server using `src/main/resources/graphql/user_table.sql`.
- Hit the GraphQL endpoint: `/api/graphql`.
  - POST JSON: preferred for real use.
  - GET query param: provided for easy testing only.
- If your security protects `/api/**`, include your JWT in `Authorization: Bearer <token>` or permit this path for local testing.

## What’s included

- `src/main/java/com/quest/questdemo/graphql/GraphQLController.java`
  - A lightweight GraphQL endpoint built with graphql‑java, no extra framework.
  - Loads the schema from classpath and wires resolvers (data fetchers).
- `src/main/java/com/quest/questdemo/graphql/User.java`
  - Simple POJO representing a user record.
- `src/main/java/com/quest/questdemo/graphql/UserDao.java`
  - JDBC access using a provided `DataSource`; queries user by id and paginated list.
- `src/main/resources/graphql/schema.graphqls`
  - GraphQL SDL (schema definition language) file.
- `src/main/resources/graphql/user_table.sql`
  - SQL Server DDL + seed data for a minimal users table.
- `pom.xml`
  - Adds `com.graphql-java:graphql-java:22.0` dependency.

## End‑to‑end flow (request → response)

1. Client sends a GraphQL request to `/api/graphql`.
   - POST with JSON body `{ "query": "...", "variables": { ... } }`.
   - Or GET with a `query` URL param for quick tests.
2. `GraphQLController` receives it and calls `graphQL.execute(...)`.
3. GraphQL Java parses the query against the SDL from `schema.graphqls`.
4. For each field, GraphQL invokes the mapped DataFetcher (resolver).
   - `user(id: String)`: calls `UserDao.findById(id)`.
   - `users(page: Int, size: Int)`: calls `UserDao.findUsers(page, size)`.
5. `UserDao` runs SQL via `JdbcTemplate` and returns `User` POJOs.
6. GraphQL Java serializes the result to the GraphQL spec format:
   - `{ "data": { ... }, "errors": [ ... ] }` (errors omitted when none).

## Schema (SDL)

Defined in `src/main/resources/graphql/schema.graphqls` and loaded from the classpath at `classpath:/graphql/schema.graphqls`.

```graphql
type User {
  id: String
  name: String
  email: String
  age: Int
  role: String
  active: Boolean
  city: String
}

type Query {
  hello: String
  user(id: String): User
  users(page: Int = 0, size: Int = 10): [User]!
}
```

Note: `hello` is declared in SDL but not wired in code; it will return `null` until you add a DataFetcher. See “Extend it” below for how to wire it in minutes.

## Controller walkthrough

File: `com.quest.questdemo.graphql.GraphQLController`

- Endpoint: `@RequestMapping("/api/graphql")`, produces JSON.
- Constructor builds a `GraphQL` instance once:
  - `loadSchemaFromClasspath("/graphql/schema.graphqls")` parses the SDL.
  - `buildRuntimeWiring()` binds resolvers for `Query.user` and `Query.users`.
  - `SchemaGenerator().makeExecutableSchema(...)` builds the runtime schema.
- Resolvers (DataFetchers):
  - `userFetcher()`: extracts `id` arg and returns a single `User` or `null`.
  - `usersFetcher()`: reads `page` and `size` (defaults 0 and 10) and returns a list.
- Execution:
  - `runGraphQL(query, variables)` builds an `ExecutionInput`, executes, and returns `result.toSpecification()` so the output matches the GraphQL spec.
- HTTP methods:
  - `POST /api/graphql` with JSON: `{ "query": "...", "variables": { ... } }`.
  - `GET  /api/graphql?query=...` for quick smoke tests (URL‑encode the query).

### Deep dive: line‑by‑line for buildGraphQL, buildRuntimeWiring, and DataFetchers

These snippets are from `GraphQLController` and explain exactly what each line does.

#### buildGraphQL()

```java
private GraphQL buildGraphQL() {
    TypeDefinitionRegistry typeRegistry = loadSchemaFromClasspath("/graphql/schema.graphqls");
    RuntimeWiring wiring = buildRuntimeWiring();
    GraphQLSchema schema = new SchemaGenerator().makeExecutableSchema(typeRegistry, wiring);
    return GraphQL.newGraphQL(schema).build();
}
```

- `loadSchemaFromClasspath("/graphql/schema.graphqls")`
  - Reads the SDL file from the classpath (the leading `/` means absolute within the classpath) and parses it into a `TypeDefinitionRegistry` using `SchemaParser`.
  - If the resource isn’t found, the helper throws a clear `IllegalStateException`.
- `buildRuntimeWiring()`
  - Produces a `RuntimeWiring` object that maps schema fields to resolvers (DataFetchers). Think of it as the routing table from SDL fields to Java code.
- `new SchemaGenerator().makeExecutableSchema(typeRegistry, wiring)`
  - Combines parsed types (SDL) and runtime wiring into an executable `GraphQLSchema`.
  - Also validates the schema (e.g., missing resolvers for fields that require them will be surfaced during execution).
- `GraphQL.newGraphQL(schema).build()`
  - Instantiates a thread‑safe `GraphQL` engine you can reuse for all requests.

#### buildRuntimeWiring()

```java
private RuntimeWiring buildRuntimeWiring() {
    return RuntimeWiring.newRuntimeWiring()
            .type("Query", builder -> builder
                    .dataFetcher("user", userFetcher())
                    .dataFetcher("users", usersFetcher()))
            .build();
}
```

- `RuntimeWiring.newRuntimeWiring()`
  - Starts a builder for wiring types and fields.
- `.type("Query", builder -> builder ...)`
  - Selects the SDL type named `Query` (the root query type) and configures its fields.
- `.dataFetcher("user", userFetcher())`
  - Binds the `user` field on `Query` to the Java function returned by `userFetcher()`.
- `.dataFetcher("users", usersFetcher())`
  - Binds the `users` field on `Query` to the Java function returned by `usersFetcher()`.
- `.build()`
  - Produces an immutable `RuntimeWiring` instance used to build the executable schema.

Note: `hello` exists in the SDL but is not wired here; without a DataFetcher it resolves to `null` (which is acceptable for optional fields). Add a fetcher if you want it to return a value.

#### DataFetchers

```java
private DataFetcher<User> userFetcher() {
    return env -> {
        String id = argAsString(env.getArgument("id"));
        return id == null ? null : userDao.findById(id);
    };
}
```

- The function receives a `DataFetchingEnvironment` (`env`) per field execution.
- `env.getArgument("id")` retrieves the GraphQL argument `id`. Type coercion is handled by graphql‑java, but `argAsString(...)` normalizes odd cases (e.g., `char[]`).
- If `id` is missing or `null`, returning `null` for the field is valid. Otherwise it delegates to `UserDao.findById(id)`.

```java
private DataFetcher<java.util.List<User>> usersFetcher() {
    return env -> {
        Integer page = env.getArgument("page");
        Integer size = env.getArgument("size");
        int p = page == null ? 0 : page;
        int s = size == null ? 10 : size;
        return userDao.findUsers(p, s);
    };
}
```

- Optional args default to `null` when not supplied; the code applies defaults `page=0`, `size=10`.
- Delegates to `UserDao.findUsers(p, s)` which uses SQL Server `OFFSET ... FETCH NEXT` to paginate.
- The SDL declares `[User]!` (non‑null list). The method always returns a list (possibly empty), not `null`, satisfying the contract.

Helper used by fetchers:

```java
private String argAsString(Object raw) {
    if (raw == null) return null;
    if (raw instanceof char[]) return new String((char[]) raw);
    return String.valueOf(raw);
}
```

- Defensive conversion ensuring any provided argument becomes a Java `String`.
- Avoids surprises from transport encodings or custom input coercions.

## DAO and database

File: `com.quest.questdemo.graphql.UserDao`

- Uses `JdbcTemplate` constructed from an injected `DataSource`.
- Row mapping is explicit (non‑lambda `RowMapper<User>`) for clarity.
- Methods:
  - `findById(String id)`: returns `User` or `null` when not found.
  - `findUsers(int page, int size)`: paginated list using `OFFSET ... FETCH NEXT`.
    - Orders by `CONVERT(INT, id)` so ids like `'10'` sort numerically, not lexically.

Data source: this app expects a `DataSource` bean configured by your existing app config or container. No changes are required in this tutorial beyond having a working DB connection.

Table and seed data: run `src/main/resources/graphql/user_table.sql` in SQL Server.

```sql
CREATE TABLE dbo.GraphQLUsers (
  id NVARCHAR(50) PRIMARY KEY,
  name NVARCHAR(100) NOT NULL,
  email NVARCHAR(150) NOT NULL,
  age INT NULL,
  role NVARCHAR(50) NULL,
  active BIT NOT NULL,
  city NVARCHAR(100) NULL
);

INSERT INTO dbo.GraphQLUsers (id, name, email, age, role, active, city) VALUES
('1','Alice','alice@example.com',28,'ADMIN',1,'New York'),
('2','Bob','bob@example.com',32,'USER',0,'London'),
('3','Charlie','charlie@example.com',24,'USER',1,'Paris');
```

## Try it out

Security note: if `/api/**` is protected in your security chain, include your JWT: `Authorization: Bearer <token>`. For local testing, you can temporarily permit `/api/graphql`.

### POST (recommended)

Request

```http
POST /api/graphql HTTP/1.1
Content-Type: application/json

{ "query": "{ user(id:\"1\"){ id name email role active city } }" }
```

Response

```json
{
  "data": {
    "user": {
      "id": "1",
      "name": "Alice",
      "email": "alice@example.com",
      "role": "ADMIN",
      "active": true,
      "city": "New York"
    }
  }
}
```

With variables

```json
{
  "query": "query($id:String){ user(id:$id){ id name } }",
  "variables": { "id": "2" }
}
```

### GET (for quick tests)

URL‑encode your query to avoid issues with special characters.

- Single user
  - `/api/graphql?query=%7Buser(id%3A%221%22)%7Bid%20name%20email%7D%7D`
- Paginated users (first 2)
  - `/api/graphql?query=%7Busers(page%3A0%2C%20size%3A2)%7Bid%20name%20role%7D%7D`

## Pagination contract

- `users(page: Int = 0, size: Int = 10): [User]!`
  - `page` is zero‑based.
  - `size` must be >= 1; code defaults to `10` if omitted.
  - The list is ordered by numeric `id` ascending.

## Extend it (add fields or resolvers)

Add a field (example: wire the `hello` field declared in SDL):

1. In `GraphQLController.buildRuntimeWiring()`, add a DataFetcher:
   ```java
   .type("Query", builder -> builder
       .dataFetcher("hello", env -> "Hello GraphQL")
       .dataFetcher("user", userFetcher())
       .dataFetcher("users", usersFetcher())
   )
   ```
2. Redeploy. Query:
   ```graphql
   { hello }
   ```

Add a new query (e.g., `userByEmail(email: String): User`):

- Update SDL, implement a `UserDao.findByEmail`, add a DataFetcher in wiring.
- Keep resolvers small and push DB logic to the DAO.

Performance tip: for related data or multiple per‑row lookups, introduce `DataLoader` to batch and cache calls.

## Error handling

- Validation or resolver exceptions appear under the `errors` array with path info.
- When no user is found, `user` returns `null` (no error) by design.
- For unexpected failures (e.g., DB down), GraphQL returns `{ "data": null, "errors": [ ... ] }`.

## Troubleshooting

- 404 Not Found on `/api/graphql`
  - Ensure component scanning picks up `com.quest.questdemo.graphql`.
  - Confirm the deployed context path and endpoint URL.
- 401/403 Unauthorized
  - Your security chain likely protects `/api/**`. Add a valid JWT or permit the path during development.
- Schema file not found
  - The controller loads `classpath:/graphql/schema.graphqls`. Verify the resource exists in the built WAR under `WEB-INF/classes/graphql/schema.graphqls`.
- Query argument issues
  - URL‑encode GET queries. For POST, prefer variables to avoid escaping problems.
- DB connection errors
  - Ensure your `DataSource` is configured and the `mssql-jdbc` dependency is present (it is in `pom.xml`).
- Pagination returns empty too soon
  - Remember `page` is zero‑based and `size >= 1`. Data is ordered by numeric id.

## Why graphql‑java (not Spring for GraphQL)?

The goal was a minimal, framework‑free demo that’s easy to drop into a non‑Boot MVC app, with only one extra dependency and a handful of files. You can later migrate to Spring for GraphQL if you prefer its annotations and tooling.

## Versions

- Java 17
- Spring 6.0.x (Web MVC + JDBC)
- graphql‑java 22.0
- SQL Server

## File map (for quick orientation)

- Java
  - `com.quest.questdemo.graphql.GraphQLController` — endpoint + wiring + execution
  - `com.quest.questdemo.graphql.UserDao` — JDBC queries
  - `com.quest.questdemo.graphql.User` — POJO
- Resources
  - `graphql/schema.graphqls` — SDL
  - `graphql/user_table.sql` — DDL + seed

That’s it—you have a clean, minimal GraphQL endpoint that you can extend as needed while keeping the code easy to reason about and remove if desired.
