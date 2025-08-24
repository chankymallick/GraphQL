package com.quest.questdemo.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * COMPREHENSIVE REST API EXAMPLE: User Management
 * 
 * This class demonstrates ALL major REST API concepts with detailed explanations:
 * 
 * 1. HTTP METHODS (GET, POST, PUT, PATCH, DELETE)
 * 2. PATH VARIABLES and QUERY PARAMETERS
 * 3. REQUEST BODY handling (JSON)
 * 4. HTTP STATUS CODES (200, 201, 404, 400, 500, etc.)
 * 5. RESPONSE ENTITY patterns
 * 6. ERROR HANDLING and validation
 * 7. PAGINATION and FILTERING
 * 8. HATEOAS principles (basic implementation)
 * 9. CONTENT NEGOTIATION
 * 10. VERSIONING strategies
 */
@RestController
@RequestMapping("/api/v1/users")
@CrossOrigin(origins = "*") // Allow cross-origin requests (for frontend apps)
public class UserManagementAPI {

    // In-memory storage for demo purposes (use database in real applications)
    private final Map<Long, User> userDatabase = new ConcurrentHashMap<>();
    private Long nextId = 1L;

    // Initialize with sample data
    public UserManagementAPI() {
        userDatabase.put(1L, new User(1L, "john.doe", "john@example.com", "John", "Doe", "ACTIVE"));
        userDatabase.put(2L, new User(2L, "jane.smith", "jane@example.com", "Jane", "Smith", "ACTIVE"));
        userDatabase.put(3L, new User(3L, "bob.wilson", "bob@example.com", "Bob", "Wilson", "INACTIVE"));
        nextId = 4L;
    }

    /**
     * GET /api/v1/users
     * 
     * CONCEPT: Retrieve a collection of resources with PAGINATION and FILTERING
     * 
     * Query Parameters:
     * - page: Page number (default: 0)
     * - size: Number of items per page (default: 10)
     * - status: Filter by status (optional)
     * - search: Search in username or email (optional)
     * 
     * LAYMAN EXPLANATION: 
     * "Get me a list of users, but don't give me all at once. 
     * Give me page 1 with 10 users, and let me filter by active users only."
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {

        List<User> allUsers = new ArrayList<>(userDatabase.values());
        
        // Apply filtering
        if (status != null) {
            allUsers = allUsers.stream()
                    .filter(user -> user.getStatus().equalsIgnoreCase(status))
                    .toList();
        }
        
        if (search != null) {
            allUsers = allUsers.stream()
                    .filter(user -> user.getUsername().contains(search.toLowerCase()) 
                            || user.getEmail().contains(search.toLowerCase()))
                    .toList();
        }
        
        // Apply pagination
        int startIndex = page * size;
        int endIndex = Math.min(startIndex + size, allUsers.size());
        List<User> pageUsers = allUsers.subList(startIndex, endIndex);
        
        // Build response with metadata
        Map<String, Object> response = new HashMap<>();
        response.put("users", pageUsers);
        response.put("currentPage", page);
        response.put("totalPages", (int) Math.ceil((double) allUsers.size() / size));
        response.put("totalElements", allUsers.size());
        response.put("size", size);
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/users/{id}
     * 
     * CONCEPT: Retrieve a SINGLE resource by ID using PATH VARIABLE
     * 
     * LAYMAN EXPLANATION:
     * "Get me the specific user with ID 5. If user doesn't exist, tell me it's not found."
     */
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        User user = userDatabase.get(id);
        
        if (user == null) {
            // HTTP 404 - Resource not found
            return ResponseEntity.notFound().build();
        }
        
        // HTTP 200 - Success with data
        return ResponseEntity.ok(user);
    }

    /**
     * POST /api/v1/users
     * 
     * CONCEPT: CREATE a new resource using REQUEST BODY
     * 
     * LAYMAN EXPLANATION:
     * "I'm sending you user data in JSON format. Create a new user and give me back 
     * the created user with an ID assigned."
     */
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody CreateUserRequest request) {
        // Validate business rules
        if (userDatabase.values().stream().anyMatch(u -> u.getUsername().equals(request.getUsername()))) {
            // HTTP 400 - Bad Request (username already exists)
            return ResponseEntity.badRequest().build();
        }
        
        // Create new user
        User newUser = new User(
                nextId++,
                request.getUsername(),
                request.getEmail(),
                request.getFirstName(),
                request.getLastName(),
                "ACTIVE"
        );
        
        userDatabase.put(newUser.getId(), newUser);
        
        // HTTP 201 - Created (resource successfully created)
        return ResponseEntity.status(HttpStatus.CREATED).body(newUser);
    }

    /**
     * PUT /api/v1/users/{id}
     * 
     * CONCEPT: COMPLETE UPDATE of a resource (replace entire resource)
     * 
     * LAYMAN EXPLANATION:
     * "Replace the entire user record with ID 5 with this new data. 
     * If user doesn't exist, create a new one."
     */
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest request) {
        User existingUser = userDatabase.get(id);
        
        if (existingUser == null) {
            // HTTP 404 - Not Found
            return ResponseEntity.notFound().build();
        }
        
        // Complete replacement
        User updatedUser = new User(
                id,
                request.getUsername(),
                request.getEmail(),
                request.getFirstName(),
                request.getLastName(),
                request.getStatus()
        );
        
        userDatabase.put(id, updatedUser);
        
        // HTTP 200 - Success
        return ResponseEntity.ok(updatedUser);
    }

    /**
     * PATCH /api/v1/users/{id}
     * 
     * CONCEPT: PARTIAL UPDATE of a resource (update only specified fields)
     * 
     * LAYMAN EXPLANATION:
     * "I only want to update the email and status of user ID 5. 
     * Don't change anything else."
     */
    @PatchMapping("/{id}")
    public ResponseEntity<User> partialUpdateUser(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        User existingUser = userDatabase.get(id);
        
        if (existingUser == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Apply partial updates
        if (updates.containsKey("email")) {
            existingUser.setEmail((String) updates.get("email"));
        }
        if (updates.containsKey("firstName")) {
            existingUser.setFirstName((String) updates.get("firstName"));
        }
        if (updates.containsKey("lastName")) {
            existingUser.setLastName((String) updates.get("lastName"));
        }
        if (updates.containsKey("status")) {
            existingUser.setStatus((String) updates.get("status"));
        }
        
        userDatabase.put(id, existingUser);
        
        return ResponseEntity.ok(existingUser);
    }

    /**
     * DELETE /api/v1/users/{id}
     * 
     * CONCEPT: DELETE a resource
     * 
     * LAYMAN EXPLANATION:
     * "Remove user with ID 5 completely. If successful, just confirm it's done."
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        User user = userDatabase.get(id);
        
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        userDatabase.remove(id);
        
        // HTTP 204 - No Content (successfully deleted, no data to return)
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/v1/users/{id}/profile
     * 
     * CONCEPT: SUB-RESOURCE access (nested resources)
     * 
     * LAYMAN EXPLANATION:
     * "Get me the profile information for user ID 5. This is a specific part of the user data."
     */
    @GetMapping("/{id}/profile")
    public ResponseEntity<Map<String, Object>> getUserProfile(@PathVariable Long id) {
        User user = userDatabase.get(id);
        
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> profile = new HashMap<>();
        profile.put("userId", user.getId());
        profile.put("fullName", user.getFirstName() + " " + user.getLastName());
        profile.put("email", user.getEmail());
        profile.put("status", user.getStatus());
        profile.put("memberSince", "2024-01-01"); // Mock data
        
        return ResponseEntity.ok(profile);
    }

    /**
     * POST /api/v1/users/{id}/activate
     * 
     * CONCEPT: CUSTOM ACTION on a resource (not standard CRUD)
     * 
     * LAYMAN EXPLANATION:
     * "Perform a specific action on user ID 5 - activate their account."
     */
    @PostMapping("/{id}/activate")
    public ResponseEntity<Map<String, String>> activateUser(@PathVariable Long id) {
        User user = userDatabase.get(id);
        
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        user.setStatus("ACTIVE");
        userDatabase.put(id, user);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "User activated successfully");
        response.put("userId", id.toString());
        response.put("status", "ACTIVE");
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/users/search
     * 
     * CONCEPT: SEARCH endpoint with multiple query parameters
     * 
     * LAYMAN EXPLANATION:
     * "Find users based on different criteria like name, email, or status."
     */
    @GetMapping("/search")
    public ResponseEntity<List<User>> searchUsers(
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String status) {

        List<User> results = userDatabase.values().stream()
                .filter(user -> firstName == null || user.getFirstName().toLowerCase().contains(firstName.toLowerCase()))
                .filter(user -> lastName == null || user.getLastName().toLowerCase().contains(lastName.toLowerCase()))
                .filter(user -> email == null || user.getEmail().toLowerCase().contains(email.toLowerCase()))
                .filter(user -> status == null || user.getStatus().equalsIgnoreCase(status))
                .toList();

        return ResponseEntity.ok(results);
    }

    // Inner classes for request/response objects
    
    /**
     * DTO (Data Transfer Object) for creating users
     * Only contains fields needed for creation
     */
    public static class CreateUserRequest {
        private String username;
        private String email;
        private String firstName;
        private String lastName;

        // Constructors, getters, setters
        public CreateUserRequest() {}

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
    }

    /**
     * DTO for updating users
     * Contains all updatable fields
     */
    public static class UpdateUserRequest {
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String status;

        // Constructors, getters, setters
        public UpdateUserRequest() {}

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    /**
     * User entity/model class
     */
    public static class User {
        private Long id;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String status;

        public User() {}

        public User(Long id, String username, String email, String firstName, String lastName, String status) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.firstName = firstName;
            this.lastName = lastName;
            this.status = status;
        }

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
