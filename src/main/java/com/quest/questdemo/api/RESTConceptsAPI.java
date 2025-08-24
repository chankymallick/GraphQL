package com.quest.questdemo.api;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * REST API CONCEPTS DEMONSTRATION
 * 
 * This class demonstrates FUNDAMENTAL REST API concepts that every developer should understand:
 * 
 * 1. HTTP METHODS and their purposes
 * 2. STATUS CODES and when to use them
 * 3. HEADERS usage
 * 4. CONTENT NEGOTIATION
 * 5. ERROR HANDLING patterns
 * 6. VALIDATION responses
 * 7. CACHING concepts
 * 8. API VERSIONING
 * 9. RATE LIMITING simulation
 * 10. DOCUMENTATION examples
 * 
 * LAYMAN EXPLANATION:
 * "This is like a reference guide showing you all the different ways 
 * APIs can talk to each other and handle different situations."
 */
@RestController
@RequestMapping("/api/v1/concepts")
@CrossOrigin(origins = "*")
public class RESTConceptsAPI {

    /**
     * HTTP STATUS CODES DEMONSTRATION
     * 
     * CONCEPT: Different HTTP status codes for different scenarios
     * 
     * LAYMAN EXPLANATION:
     * "HTTP status codes are like response messages - 200 means 'success', 
     * 404 means 'not found', 500 means 'server error', etc."
     */
    @GetMapping("/status-codes/{code}")
    public ResponseEntity<Map<String, Object>> demonstrateStatusCodes(@PathVariable int code) {
        Map<String, Object> response = new HashMap<>();
        
        return switch (code) {
            case 200 -> {
                response.put("status", "OK");
                response.put("message", "Request successful");
                response.put("explanation", "Everything worked as expected");
                yield ResponseEntity.ok(response); // 200 OK
            }
            case 201 -> {
                response.put("status", "CREATED");
                response.put("message", "Resource created successfully");
                response.put("explanation", "Something new was created");
                yield ResponseEntity.status(HttpStatus.CREATED).body(response); // 201 Created
            }
            case 400 -> {
                response.put("error", "BAD_REQUEST");
                response.put("message", "Invalid request data");
                response.put("explanation", "Client sent invalid data");
                yield ResponseEntity.badRequest().body(response); // 400 Bad Request
            }
            case 401 -> {
                response.put("error", "UNAUTHORIZED");
                response.put("message", "Authentication required");
                response.put("explanation", "You need to log in first");
                yield ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response); // 401 Unauthorized
            }
            case 403 -> {
                response.put("error", "FORBIDDEN");
                response.put("message", "Access denied");
                response.put("explanation", "You're logged in but don't have permission");
                yield ResponseEntity.status(HttpStatus.FORBIDDEN).body(response); // 403 Forbidden
            }
            case 404 -> {
                response.put("error", "NOT_FOUND");
                response.put("message", "Resource not found");
                response.put("explanation", "The requested item doesn't exist");
                yield ResponseEntity.notFound().build(); // 404 Not Found
            }
            case 409 -> {
                response.put("error", "CONFLICT");
                response.put("message", "Resource conflict");
                response.put("explanation", "The request conflicts with current state");
                yield ResponseEntity.status(HttpStatus.CONFLICT).body(response); // 409 Conflict
            }
            case 422 -> {
                response.put("error", "UNPROCESSABLE_ENTITY");
                response.put("message", "Validation failed");
                response.put("explanation", "Data format is correct but business rules failed");
                yield ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response); // 422 Unprocessable Entity
            }
            case 500 -> {
                response.put("error", "INTERNAL_SERVER_ERROR");
                response.put("message", "Server error occurred");
                response.put("explanation", "Something went wrong on our side");
                yield ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response); // 500 Internal Server Error
            }
            default -> {
                response.put("error", "Unknown status code: " + code);
                response.put("commonCodes", Arrays.asList(200, 201, 400, 401, 403, 404, 409, 422, 500));
                yield ResponseEntity.badRequest().body(response);
            }
        };
    }

    /**
     * HTTP HEADERS DEMONSTRATION
     * 
     * CONCEPT: Using HTTP headers for metadata
     * 
     * LAYMAN EXPLANATION:
     * "Headers are like envelope information - they tell you about the message 
     * without opening the actual content."
     */
    @GetMapping("/headers")
    public ResponseEntity<Map<String, Object>> demonstrateHeaders(@RequestHeader HttpHeaders headers) {
        Map<String, Object> response = new HashMap<>();
        
        // Read common headers
        response.put("userAgent", headers.getFirst("User-Agent"));
        response.put("acceptLanguage", headers.getFirst("Accept-Language"));
        response.put("authorization", headers.getFirst("Authorization") != null ? "Present" : "Not present");
        response.put("contentType", headers.getFirst("Content-Type"));
        
        // Custom response headers
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.add("X-API-Version", "1.0");
        responseHeaders.add("X-Request-ID", UUID.randomUUID().toString());
        responseHeaders.add("X-Rate-Limit", "100");
        responseHeaders.add("X-Rate-Limit-Remaining", "95");
        
        response.put("message", "Check the response headers for additional metadata");
        response.put("explanation", "Headers carry extra information about the request/response");
        
        return ResponseEntity.ok()
                .headers(responseHeaders)
                .body(response);
    }

    /**
     * CONTENT NEGOTIATION DEMONSTRATION
     * 
     * CONCEPT: Different response formats based on Accept header
     * 
     * LAYMAN EXPLANATION:
     * "The client can ask for data in different formats (JSON, XML) 
     * and the server responds accordingly."
     */
    @GetMapping(value = "/content-negotiation", produces = {"application/json", "application/xml"})
    public ResponseEntity<Map<String, Object>> demonstrateContentNegotiation(
            @RequestHeader(value = "Accept", defaultValue = "application/json") String acceptHeader) {
        
        Map<String, Object> data = new HashMap<>();
        data.put("id", 1);
        data.put("name", "Sample Data");
        data.put("description", "This data can be returned in different formats");
        data.put("requestedFormat", acceptHeader);
        
        if (acceptHeader.contains("xml")) {
            data.put("note", "You requested XML format, but Spring will handle the conversion");
        } else {
            data.put("note", "You requested JSON format (default)");
        }
        
        return ResponseEntity.ok(data);
    }

    /**
     * QUERY PARAMETERS vs PATH PARAMETERS
     * 
     * CONCEPT: Different ways to pass data in URLs
     * 
     * LAYMAN EXPLANATION:
     * "Path parameters are part of the URL structure (/users/123), 
     * while query parameters are optional filters (?status=active&page=1)."
     */
    @GetMapping("/parameters/{category}/{id}")
    public ResponseEntity<Map<String, Object>> demonstrateParameters(
            @PathVariable String category,           // Part of URL structure
            @PathVariable Long id,                   // Part of URL structure
            @RequestParam(required = false) String filter,     // Optional query parameter
            @RequestParam(defaultValue = "10") int limit,       // Query parameter with default
            @RequestParam Map<String, String> allParams) {     // All query parameters
        
        Map<String, Object> response = new HashMap<>();
        
        response.put("pathParameters", Map.of(
                "category", category,
                "id", id,
                "explanation", "These are part of the URL structure and are required"
        ));
        
        response.put("queryParameters", Map.of(
                "filter", filter,
                "limit", limit,
                "allQueryParams", allParams,
                "explanation", "These are optional and used for filtering/configuration"
        ));
        
        response.put("example", "URL: /api/v1/concepts/parameters/books/123?filter=fiction&limit=5&sort=title");
        
        return ResponseEntity.ok(response);
    }

    /**
     * ERROR HANDLING PATTERNS
     * 
     * CONCEPT: Consistent error response structure
     * 
     * LAYMAN EXPLANATION:
     * "When things go wrong, return errors in a consistent format 
     * so clients know how to handle them."
     */
    @PostMapping("/error-handling")
    public ResponseEntity<Map<String, Object>> demonstrateErrorHandling(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        List<String> errors = new ArrayList<>();
        
        // Simulate validation
        if (!request.containsKey("name") || request.get("name").toString().trim().isEmpty()) {
            errors.add("Name is required");
        }
        
        if (!request.containsKey("email") || !request.get("email").toString().contains("@")) {
            errors.add("Valid email is required");
        }
        
        if (request.containsKey("age")) {
            try {
                int age = Integer.parseInt(request.get("age").toString());
                if (age < 0 || age > 150) {
                    errors.add("Age must be between 0 and 150");
                }
            } catch (NumberFormatException e) {
                errors.add("Age must be a number");
            }
        }
        
        if (!errors.isEmpty()) {
            // Structured error response
            response.put("success", false);
            response.put("error", "VALIDATION_FAILED");
            response.put("message", "Request validation failed");
            response.put("errors", errors);
            response.put("timestamp", new Date());
            response.put("path", "/api/v1/concepts/error-handling");
            
            return ResponseEntity.badRequest().body(response);
        }
        
        // Success response
        response.put("success", true);
        response.put("message", "Data is valid");
        response.put("data", request);
        
        return ResponseEntity.ok(response);
    }

    /**
     * PAGINATION DEMONSTRATION
     * 
     * CONCEPT: Handling large datasets with pagination
     * 
     * LAYMAN EXPLANATION:
     * "Instead of returning 10,000 records at once, break them into pages 
     * of 10-50 records each for better performance."
     */
    @GetMapping("/pagination")
    public ResponseEntity<Map<String, Object>> demonstratePagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        
        // Simulate large dataset
        List<Map<String, Object>> allData = new ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", i);
            item.put("name", "Item " + i);
            item.put("category", "Category " + (i % 5 + 1));
            allData.add(item);
        }
        
        // Apply pagination
        int startIndex = page * size;
        int endIndex = Math.min(startIndex + size, allData.size());
        List<Map<String, Object>> pageData = allData.subList(startIndex, endIndex);
        
        // Build pagination metadata
        int totalPages = (int) Math.ceil((double) allData.size() / size);
        
        Map<String, Object> response = new HashMap<>();
        response.put("data", pageData);
        response.put("pagination", Map.of(
                "currentPage", page,
                "pageSize", size,
                "totalPages", totalPages,
                "totalElements", allData.size(),
                "hasNext", page < totalPages - 1,
                "hasPrevious", page > 0,
                "isFirst", page == 0,
                "isLast", page == totalPages - 1
        ));
        response.put("sort", Map.of(
                "sortBy", sortBy,
                "direction", sortDir
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * CACHING DEMONSTRATION
     * 
     * CONCEPT: Cache control headers
     * 
     * LAYMAN EXPLANATION:
     * "Tell clients how long they can keep this data before asking for fresh data again."
     */
    @GetMapping("/caching/{type}")
    public ResponseEntity<Map<String, Object>> demonstrateCaching(@PathVariable String type) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", new Date());
        response.put("data", "This is cached data for type: " + type);
        
        HttpHeaders headers = new HttpHeaders();
        
        switch (type.toLowerCase()) {
            case "no-cache":
                headers.add("Cache-Control", "no-cache, no-store, must-revalidate");
                headers.add("Pragma", "no-cache");
                headers.add("Expires", "0");
                response.put("cacheInfo", "This response should never be cached");
                break;
                
            case "short":
                headers.add("Cache-Control", "max-age=300"); // 5 minutes
                response.put("cacheInfo", "This response can be cached for 5 minutes");
                break;
                
            case "long":
                headers.add("Cache-Control", "max-age=3600"); // 1 hour
                response.put("cacheInfo", "This response can be cached for 1 hour");
                break;
                
            default:
                headers.add("Cache-Control", "max-age=60"); // 1 minute
                response.put("cacheInfo", "This response can be cached for 1 minute (default)");
        }
        
        return ResponseEntity.ok().headers(headers).body(response);
    }

    /**
     * RATE LIMITING SIMULATION
     * 
     * CONCEPT: API usage limits
     * 
     * LAYMAN EXPLANATION:
     * "Limit how many requests a client can make per hour to prevent abuse."
     */
    private static final Map<String, Integer> REQUEST_COUNTS = new HashMap<>();
    private static final int RATE_LIMIT = 100; // requests per hour
    
    @GetMapping("/rate-limiting")
    public ResponseEntity<Map<String, Object>> demonstrateRateLimiting(
            @RequestHeader(value = "X-Client-ID", defaultValue = "anonymous") String clientId) {
        
        // Simple rate limiting simulation
        int currentCount = REQUEST_COUNTS.getOrDefault(clientId, 0);
        REQUEST_COUNTS.put(clientId, currentCount + 1);
        
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Rate-Limit", String.valueOf(RATE_LIMIT));
        headers.add("X-Rate-Limit-Remaining", String.valueOf(Math.max(0, RATE_LIMIT - currentCount - 1)));
        headers.add("X-Rate-Limit-Reset", "3600"); // Reset in 1 hour
        
        Map<String, Object> response = new HashMap<>();
        
        if (currentCount >= RATE_LIMIT) {
            response.put("error", "RATE_LIMIT_EXCEEDED");
            response.put("message", "Too many requests. Try again later.");
            response.put("retryAfter", 3600);
            
            headers.add("Retry-After", "3600");
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .headers(headers)
                    .body(response);
        }
        
        response.put("message", "Request successful");
        response.put("requestCount", currentCount + 1);
        response.put("rateLimitInfo", Map.of(
                "limit", RATE_LIMIT,
                "remaining", RATE_LIMIT - currentCount - 1,
                "resetTime", "1 hour"
        ));
        
        return ResponseEntity.ok().headers(headers).body(response);
    }

    /**
     * API VERSIONING DEMONSTRATION
     * 
     * CONCEPT: Different API versions
     * 
     * LAYMAN EXPLANATION:
     * "As APIs evolve, you need different versions so old clients don't break 
     * when you add new features."
     */
    @GetMapping("/versioning")
    public ResponseEntity<Map<String, Object>> demonstrateVersioning(
            @RequestHeader(value = "API-Version", defaultValue = "1.0") String version) {
        
        Map<String, Object> response = new HashMap<>();
        
        switch (version) {
            case "1.0":
                response.put("version", "1.0");
                response.put("data", Map.of(
                        "id", 1,
                        "name", "Basic User Data"
                ));
                response.put("features", List.of("basic_info"));
                break;
                
            case "2.0":
                response.put("version", "2.0");
                response.put("data", Map.of(
                        "id", 1,
                        "name", "Enhanced User Data",
                        "email", "user@example.com",
                        "created", new Date()
                ));
                response.put("features", List.of("basic_info", "email", "timestamps"));
                break;
                
            default:
                response.put("error", "Unsupported API version: " + version);
                response.put("supportedVersions", List.of("1.0", "2.0"));
                return ResponseEntity.badRequest().body(response);
        }
        
        HttpHeaders headers = new HttpHeaders();
        headers.add("API-Version", version);
        headers.add("Supported-Versions", "1.0, 2.0");
        
        return ResponseEntity.ok().headers(headers).body(response);
    }

    /**
     * COMPREHENSIVE EXAMPLE combining multiple concepts
     * 
     * CONCEPT: Real-world API endpoint with all best practices
     */
    @GetMapping("/comprehensive")
    public ResponseEntity<Map<String, Object>> comprehensiveExample(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestHeader(value = "Accept-Language", defaultValue = "en") String language,
            @RequestHeader(value = "X-Client-ID", defaultValue = "web") String clientId) {
        
        // Simulate business logic
        Map<String, Object> response = new HashMap<>();
        
        // Add internationalization
        Map<String, String> messages = language.startsWith("es") ? 
                Map.of("welcome", "Bienvenido", "success", "Éxito") :
                Map.of("welcome", "Welcome", "success", "Success");
        
        response.put("message", messages.get("success"));
        response.put("clientInfo", Map.of(
                "clientId", clientId,
                "language", language,
                "requestTime", new Date()
        ));
        
        // Add pagination
        response.put("pagination", Map.of(
                "page", page,
                "size", size,
                "hasNext", true,
                "hasPrevious", page > 0
        ));
        
        // Add search info
        if (search != null) {
            response.put("search", Map.of(
                    "query", search,
                    "resultsFound", 25
            ));
        }
        
        // Set comprehensive headers
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-API-Version", "1.0");
        headers.add("X-Request-ID", UUID.randomUUID().toString());
        headers.add("X-Response-Time", "150ms");
        headers.add("Cache-Control", "max-age=300");
        headers.add("Content-Language", language);
        
        return ResponseEntity.ok().headers(headers).body(response);
    }
}
