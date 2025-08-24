package com.quest.questdemo.graphql;

/**
 * Minimal, framework-free GraphQL endpoint for a non-Boot Spring MVC app.
 *
 * What this controller does
 * - Exposes a single HTTP endpoint at "/api/graphql" supporting POST (JSON) and GET (query param) for quick testing.
 * - Loads the GraphQL schema from classpath using SDL:
 *   - File: /src/main/resources/graphql/schema.graphqls
 *   - Classpath location: classpath:/graphql/schema.graphqls
 * - Binds resolvers (data fetchers) for two demo fields:
 *   - Query.hello -> returns "Hello GraphQL"
 *   - Query.user(id: String) -> returns a simple object { id, name }
 *
 * Why GET is provided
 * - In MVC apps with CSRF enabled, POST can be blocked without a token. GET allows easy testing from Postman/curl.
 * - For production, prefer POST. Keep GET only for dev/testing.
 *
 * How to call (examples)
 * - GET (URL-encoded to satisfy Tomcat/RFC rules):
 *   /api/graphql?query=%7Bhello%7D
 *   /api/graphql?query=%7Buser(id:%221%22)%7Bid%20name%7D%7D
 * - POST (recommended):
 *   Content-Type: application/json
 *   Body: { "query": "{ user(id:\"1\"){ id name } }" }
 *
 * Notes
 * - If your security config doesn't permit "/api/graphql", you may get 401/403. Permit this path or switch to a permitted prefix.
 * - Schema is intentionally tiny; extend schema.graphqls and add extra dataFetchers in the wiring below as needed.
 */

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import graphql.ExecutionInput;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import graphql.schema.DataFetcher;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping(path = "/api/graphql", produces = MediaType.APPLICATION_JSON_VALUE)
public class GraphQLController {

    private final GraphQL graphQL;
    @Autowired private UserDao userDao;

    /**
     * Builds the executable GraphQL schema from SDL and wires minimal demo resolvers.
     */
    public GraphQLController() {
        this.graphQL = buildGraphQL();
    }

    // --- Helpers: build GraphQL instance ---
    private GraphQL buildGraphQL() {
        TypeDefinitionRegistry typeRegistry = loadSchemaFromClasspath("/graphql/schema.graphqls");
        RuntimeWiring wiring = buildRuntimeWiring();
        GraphQLSchema schema = new SchemaGenerator().makeExecutableSchema(typeRegistry, wiring);
        return GraphQL.newGraphQL(schema).build();
    }

    private TypeDefinitionRegistry loadSchemaFromClasspath(String path) {
        InputStream is = getClass().getResourceAsStream(path);
        if (is == null) throw new IllegalStateException("GraphQL schema file not found at classpath:" + path);
        return new SchemaParser().parse(new InputStreamReader(is, StandardCharsets.UTF_8));
    }

    private RuntimeWiring buildRuntimeWiring() {
        return RuntimeWiring.newRuntimeWiring()
                .type("Query", builder -> builder
                        .dataFetcher("user", userFetcher())
                        .dataFetcher("users", usersFetcher()))
                .build();
    }

    // --- DataFetchers (Resolvers) ---
    private DataFetcher<User> userFetcher() {
        return env -> {
            String id = argAsString(env.getArgument("id"));
            return id == null ? null : userDao.findById(id);
        };
    }

    private DataFetcher<java.util.List<User>> usersFetcher() {
        return env -> {
            Integer page = env.getArgument("page");
            Integer size = env.getArgument("size");
            int p = page == null ? 0 : page;
            int s = size == null ? 10 : size;
            return userDao.findUsers(p, s);
        };
    }

    private String argAsString(Object raw) {
        if (raw == null) return null;
        if (raw instanceof char[]) return new String((char[]) raw);
        return String.valueOf(raw);
    }

    /**
     * Standard GraphQL HTTP endpoint (POST JSON).
     * Request body shape: { "query": "...", "variables": { ... } }
     * Example: { "query": "{ user(id:\"1\"){ id name } }" }
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> execute(@RequestBody Map<String, Object> body) {
        String query = (String) body.get("query");
        @SuppressWarnings("unchecked")
        Map<String, Object> vars = body.get("variables") instanceof Map ? (Map<String, Object>) body.get("variables") : Map.of();
        return runGraphQL(query, vars);
    }

    /**
     * GraphQL endpoint via GET for quick testing.
     * Example: /api/graphql?query={hello}
     * URL-encoded for complex queries: /api/graphql?query=%7Buser(id:%221%22)%7Bid%20name%7D%7D
     */
    @GetMapping
    public Map<String, Object> executeGet(@RequestParam String query, HttpServletRequest request) {
        return runGraphQL(query, Map.of());
    }

    private Map<String, Object> runGraphQL(String query, Map<String, Object> variables) {
        ExecutionResult result = graphQL.execute(
                ExecutionInput.newExecutionInput().query(query).variables(variables).build()
        );
        return result.toSpecification();
    }
}
