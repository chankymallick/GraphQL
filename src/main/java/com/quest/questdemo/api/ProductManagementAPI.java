package com.quest.questdemo.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PRODUCT MANAGEMENT API - Demonstrates E-COMMERCE REST patterns
 * 
 * This API shows common e-commerce operations with:
 * 1. INVENTORY management
 * 2. PRICE calculations
 * 3. CATEGORY filtering
 * 4. STOCK validation
 * 5. BATCH operations
 * 6. COMPLEX search queries
 * 7. BUSINESS RULES validation
 * 
 * LAYMAN EXPLANATION:
 * "This is like managing an online store's product catalog where you can add products, 
 * update prices, check stock, and help customers find what they're looking for."
 */
@RestController
@RequestMapping("/api/v1/products")
@CrossOrigin(origins = "*")
public class ProductManagementAPI {

    private final Map<Long, Product> productDatabase = new ConcurrentHashMap<>();
    private Long nextId = 1L;

    // Initialize with sample products
    public ProductManagementAPI() {
        productDatabase.put(1L, new Product(1L, "Laptop Pro 15", "Electronics", "High-performance laptop", 1299.99, 25, true));
        productDatabase.put(2L, new Product(2L, "Wireless Headphones", "Electronics", "Noise-canceling headphones", 199.99, 50, true));
        productDatabase.put(3L, new Product(3L, "Coffee Mug", "Home & Kitchen", "Ceramic coffee mug", 12.99, 0, false));
        productDatabase.put(4L, new Product(4L, "Running Shoes", "Sports", "Lightweight running shoes", 89.99, 15, true));
        nextId = 5L;
    }

    /**
     * GET /api/v1/products
     * 
     * CONCEPT: Advanced FILTERING and SORTING
     * 
     * LAYMAN EXPLANATION:
     * "Show me products, but let me filter by category, price range, and whether they're in stock.
     * Also let me sort by price or name."
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDirection) {

        List<Product> allProducts = new ArrayList<>(productDatabase.values());
        
        // Apply filters
        if (category != null) {
            allProducts = allProducts.stream()
                    .filter(p -> p.getCategory().equalsIgnoreCase(category))
                    .toList();
        }
        
        if (minPrice != null) {
            allProducts = allProducts.stream()
                    .filter(p -> p.getPrice() >= minPrice)
                    .toList();
        }
        
        if (maxPrice != null) {
            allProducts = allProducts.stream()
                    .filter(p -> p.getPrice() <= maxPrice)
                    .toList();
        }
        
        if (inStock != null) {
            allProducts = allProducts.stream()
                    .filter(p -> p.isAvailable() == inStock)
                    .toList();
        }
        
        // Apply sorting
        Comparator<Product> comparator = switch (sortBy.toLowerCase()) {
            case "price" -> Comparator.comparing(Product::getPrice);
            case "stock" -> Comparator.comparing(Product::getStockQuantity);
            case "category" -> Comparator.comparing(Product::getCategory);
            default -> Comparator.comparing(Product::getName);
        };
        
        if ("desc".equalsIgnoreCase(sortDirection)) {
            comparator = comparator.reversed();
        }
        
        allProducts.sort(comparator);
        
        // Apply pagination
        int startIndex = page * size;
        int endIndex = Math.min(startIndex + size, allProducts.size());
        List<Product> pageProducts = allProducts.subList(startIndex, endIndex);
        
        Map<String, Object> response = new HashMap<>();
        response.put("products", pageProducts);
        response.put("pagination", Map.of(
                "currentPage", page,
                "totalPages", (int) Math.ceil((double) allProducts.size() / size),
                "totalElements", allProducts.size(),
                "size", size
        ));
        response.put("filters", Map.of(
                "category", category,
                "minPrice", minPrice,
                "maxPrice", maxPrice,
                "inStock", inStock
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/products/{id}
     * 
     * CONCEPT: Single resource with DETAILED information
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getProductById(@PathVariable Long id) {
        Product product = productDatabase.get(id);
        
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Return detailed product information
        Map<String, Object> response = new HashMap<>();
        response.put("product", product);
        response.put("stockStatus", product.getStockQuantity() > 0 ? "IN_STOCK" : "OUT_OF_STOCK");
        response.put("stockLevel", getStockLevel(product.getStockQuantity()));
        response.put("priceInfo", Map.of(
                "basePrice", product.getPrice(),
                "currency", "USD",
                "taxIncluded", false
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/products
     * 
     * CONCEPT: CREATE with BUSINESS VALIDATION
     * 
     * LAYMAN EXPLANATION:
     * "Add a new product to the store, but check that the price makes sense 
     * and we have proper product information."
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createProduct(@RequestBody CreateProductRequest request) {
        Map<String, Object> response = new HashMap<>();
        
        // Business validation
        List<String> errors = new ArrayList<>();
        
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            errors.add("Product name is required");
        }
        
        if (request.getPrice() == null || request.getPrice() <= 0) {
            errors.add("Price must be greater than 0");
        }
        
        if (request.getStockQuantity() == null || request.getStockQuantity() < 0) {
            errors.add("Stock quantity cannot be negative");
        }
        
        if (!errors.isEmpty()) {
            response.put("errors", errors);
            return ResponseEntity.badRequest().body(response);
        }
        
        // Create new product
        Product newProduct = new Product(
                nextId++,
                request.getName(),
                request.getCategory() != null ? request.getCategory() : "General",
                request.getDescription(),
                request.getPrice(),
                request.getStockQuantity(),
                request.getStockQuantity() > 0
        );
        
        productDatabase.put(newProduct.getId(), newProduct);
        
        response.put("message", "Product created successfully");
        response.put("product", newProduct);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * PUT /api/v1/products/{id}/stock
     * 
     * CONCEPT: UPDATE SPECIFIC PROPERTY with validation
     * 
     * LAYMAN EXPLANATION:
     * "Update just the stock quantity of a product - like when new inventory arrives 
     * or when someone buys something."
     */
    @PutMapping("/{id}/stock")
    public ResponseEntity<Map<String, Object>> updateStock(@PathVariable Long id, @RequestBody StockUpdateRequest request) {
        Product product = productDatabase.get(id);
        
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        
        int oldStock = product.getStockQuantity();
        int newStock = request.getQuantity();
        
        if (newStock < 0) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Stock quantity cannot be negative");
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        product.setStockQuantity(newStock);
        product.setAvailable(newStock > 0);
        productDatabase.put(id, product);
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Stock updated successfully");
        response.put("product", product);
        response.put("stockChange", Map.of(
                "previousStock", oldStock,
                "newStock", newStock,
                "changeAmount", newStock - oldStock
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/products/{id}/purchase
     * 
     * CONCEPT: BUSINESS OPERATION with stock validation
     * 
     * LAYMAN EXPLANATION:
     * "Someone wants to buy this product. Check if we have enough stock, 
     * then reduce the stock quantity."
     */
    @PostMapping("/{id}/purchase")
    public ResponseEntity<Map<String, Object>> purchaseProduct(@PathVariable Long id, @RequestBody PurchaseRequest request) {
        Product product = productDatabase.get(id);
        Map<String, Object> response = new HashMap<>();
        
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        
        if (request.getQuantity() <= 0) {
            response.put("error", "Purchase quantity must be greater than 0");
            return ResponseEntity.badRequest().body(response);
        }
        
        if (product.getStockQuantity() < request.getQuantity()) {
            response.put("error", "Insufficient stock");
            response.put("requestedQuantity", request.getQuantity());
            response.put("availableStock", product.getStockQuantity());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response); // HTTP 409 - Conflict
        }
        
        // Process purchase
        int newStock = product.getStockQuantity() - request.getQuantity();
        product.setStockQuantity(newStock);
        product.setAvailable(newStock > 0);
        productDatabase.put(id, product);
        
        // Calculate total
        double totalPrice = product.getPrice() * request.getQuantity();
        
        response.put("message", "Purchase completed successfully");
        response.put("purchaseDetails", Map.of(
                "productName", product.getName(),
                "quantity", request.getQuantity(),
                "unitPrice", product.getPrice(),
                "totalPrice", totalPrice,
                "remainingStock", newStock
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/products/categories
     * 
     * CONCEPT: AGGREGATION endpoint - get summary data
     * 
     * LAYMAN EXPLANATION:
     * "Show me all the product categories and how many products are in each category."
     */
    @GetMapping("/categories")
    public ResponseEntity<Map<String, Object>> getProductCategories() {
        Map<String, Integer> categoryCounts = new HashMap<>();
        
        for (Product product : productDatabase.values()) {
            categoryCounts.merge(product.getCategory(), 1, Integer::sum);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("categories", categoryCounts);
        response.put("totalCategories", categoryCounts.size());
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/products/batch
     * 
     * CONCEPT: BATCH OPERATIONS - process multiple items at once
     * 
     * LAYMAN EXPLANATION:
     * "Let me add multiple products at once instead of one by one - 
     * like bulk importing from a spreadsheet."
     */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Object>> createProductsBatch(@RequestBody List<CreateProductRequest> requests) {
        Map<String, Object> response = new HashMap<>();
        List<Product> createdProducts = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < requests.size(); i++) {
            CreateProductRequest request = requests.get(i);
            
            try {
                // Basic validation
                if (request.getName() == null || request.getPrice() == null || request.getPrice() <= 0) {
                    errors.add("Product " + (i + 1) + ": Invalid data");
                    continue;
                }
                
                Product newProduct = new Product(
                        nextId++,
                        request.getName(),
                        request.getCategory() != null ? request.getCategory() : "General",
                        request.getDescription(),
                        request.getPrice(),
                        request.getStockQuantity() != null ? request.getStockQuantity() : 0,
                        request.getStockQuantity() != null && request.getStockQuantity() > 0
                );
                
                productDatabase.put(newProduct.getId(), newProduct);
                createdProducts.add(newProduct);
                
            } catch (Exception e) {
                errors.add("Product " + (i + 1) + ": " + e.getMessage());
            }
        }
        
        response.put("createdCount", createdProducts.size());
        response.put("errorCount", errors.size());
        response.put("createdProducts", createdProducts);
        
        if (!errors.isEmpty()) {
            response.put("errors", errors);
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/products/low-stock
     * 
     * CONCEPT: FILTERED VIEW with business logic
     * 
     * LAYMAN EXPLANATION:
     * "Show me products that are running low on stock so I can reorder them."
     */
    @GetMapping("/low-stock")
    public ResponseEntity<List<Map<String, Object>>> getLowStockProducts(@RequestParam(defaultValue = "5") int threshold) {
        List<Map<String, Object>> lowStockProducts = productDatabase.values().stream()
                .filter(p -> p.getStockQuantity() <= threshold && p.getStockQuantity() > 0)
                .map(p -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", p.getId());
                    item.put("name", p.getName());
                    item.put("currentStock", p.getStockQuantity());
                    item.put("category", p.getCategory());
                    item.put("urgencyLevel", p.getStockQuantity() <= 2 ? "CRITICAL" : "LOW");
                    return item;
                })
                .toList();
        
        return ResponseEntity.ok(lowStockProducts);
    }

    // Helper method
    private String getStockLevel(int quantity) {
        if (quantity == 0) return "OUT_OF_STOCK";
        if (quantity <= 5) return "LOW_STOCK";
        if (quantity <= 20) return "MEDIUM_STOCK";
        return "HIGH_STOCK";
    }

    // Request/Response DTOs
    public static class CreateProductRequest {
        private String name;
        private String category;
        private String description;
        private Double price;
        private Integer stockQuantity;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        public Double getPrice() { return price; }
        public void setPrice(Double price) { this.price = price; }
        
        public Integer getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    }

    public static class StockUpdateRequest {
        private int quantity;
        
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }

    public static class PurchaseRequest {
        private int quantity;
        
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }

    // Product entity
    public static class Product {
        private Long id;
        private String name;
        private String category;
        private String description;
        private double price;
        private int stockQuantity;
        private boolean available;

        public Product() {}

        public Product(Long id, String name, String category, String description, double price, int stockQuantity, boolean available) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.description = description;
            this.price = price;
            this.stockQuantity = stockQuantity;
            this.available = available;
        }

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        
        public int getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
        
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }
}
