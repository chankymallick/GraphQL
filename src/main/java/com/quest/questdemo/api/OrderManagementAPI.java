package com.quest.questdemo.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ORDER MANAGEMENT API - Demonstrates COMPLEX BUSINESS OPERATIONS
 * 
 * This API shows advanced REST concepts:
 * 1. WORKFLOW management (order states)
 * 2. NESTED RESOURCES (order items)
 * 3. CALCULATED FIELDS (totals, taxes)
 * 4. STATUS TRANSITIONS
 * 5. CONDITIONAL OPERATIONS
 * 6. BUSINESS RULES enforcement
 * 7. AUDIT TRAIL
 * 8. REPORTING endpoints
 * 
 * LAYMAN EXPLANATION:
 * "This manages customer orders from creation to delivery - like an online shopping cart 
 * that becomes an order, gets processed, shipped, and delivered."
 */
@RestController
@RequestMapping("/api/v1/orders")
@CrossOrigin(origins = "*")
public class  OrderManagementAPI {

    private final Map<Long, Order> orderDatabase = new ConcurrentHashMap<>();
    private Long nextOrderId = 1000L; // Start with 1000 for realistic order numbers

    // Initialize with sample orders
    public OrderManagementAPI() {
        // Sample order 1
        Order order1 = new Order(1000L, "customer1@example.com", OrderStatus.DELIVERED);
        order1.addItem(new OrderItem(1L, "Laptop Pro 15", 1, 1299.99));
        order1.addItem(new OrderItem(2L, "Wireless Mouse", 1, 29.99));
        order1.calculateTotals();
        orderDatabase.put(1000L, order1);

        // Sample order 2
        Order order2 = new Order(1001L, "customer2@example.com", OrderStatus.PROCESSING);
        order2.addItem(new OrderItem(3L, "Coffee Mug", 2, 12.99));
        order2.calculateTotals();
        orderDatabase.put(1001L, order2);

        nextOrderId = 1002L;
    }

    /**
     * GET /api/v1/orders
     * 
     * CONCEPT: LIST with STATUS FILTERING and DATE RANGES
     * 
     * LAYMAN EXPLANATION:
     * "Show me orders, but let me filter by status (like 'pending' or 'delivered') 
     * and date range (like 'orders from last week')."
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(defaultValue = "orderDate") String sortBy) {

        List<Order> allOrders = new ArrayList<>(orderDatabase.values());
        
        // Apply filters
        if (status != null) {
            allOrders = allOrders.stream()
                    .filter(order -> order.getStatus().name().equalsIgnoreCase(status))
                    .toList();
        }
        
        if (customerEmail != null) {
            allOrders = allOrders.stream()
                    .filter(order -> order.getCustomerEmail().toLowerCase().contains(customerEmail.toLowerCase()))
                    .toList();
        }
        
        // Apply sorting
        Comparator<Order> comparator = switch (sortBy.toLowerCase()) {
            case "total" -> Comparator.comparing(Order::getTotalAmount);
            case "status" -> Comparator.comparing(order -> order.getStatus().name());
            case "customer" -> Comparator.comparing(Order::getCustomerEmail);
            default -> Comparator.comparing(Order::getOrderDate).reversed(); // Latest first
        };
        
        allOrders.sort(comparator);
        
        // Apply pagination
        int startIndex = page * size;
        int endIndex = Math.min(startIndex + size, allOrders.size());
        List<Order> pageOrders = allOrders.subList(startIndex, endIndex);
        
        // Build response with summary statistics
        Map<String, Object> response = new HashMap<>();
        response.put("orders", pageOrders);
        response.put("pagination", Map.of(
                "currentPage", page,
                "totalPages", (int) Math.ceil((double) allOrders.size() / size),
                "totalElements", allOrders.size()
        ));
        
        // Add summary statistics
        double totalRevenue = allOrders.stream().mapToDouble(Order::getTotalAmount).sum();
        Map<OrderStatus, Long> statusCounts = new HashMap<>();
        for (Order order : allOrders) {
            statusCounts.merge(order.getStatus(), 1L, Long::sum);
        }
        
        response.put("summary", Map.of(
                "totalRevenue", totalRevenue,
                "statusBreakdown", statusCounts
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/orders/{id}
     * 
     * CONCEPT: DETAILED VIEW with calculated fields
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getOrderById(@PathVariable Long id) {
        Order order = orderDatabase.get(id);
        
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("order", order);
        response.put("itemCount", order.getItems().size());
        response.put("canCancel", order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.PROCESSING);
        response.put("canRefund", order.getStatus() == OrderStatus.DELIVERED);
        response.put("estimatedDelivery", calculateEstimatedDelivery(order));
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/orders
     * 
     * CONCEPT: CREATE with COMPLEX VALIDATION and CALCULATIONS
     * 
     * LAYMAN EXPLANATION:
     * "Create a new order - check that all items are valid, calculate taxes and totals, 
     * and set up the order for processing."
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody CreateOrderRequest request) {
        Map<String, Object> response = new HashMap<>();
        
        // Validation
        List<String> errors = new ArrayList<>();
        
        if (request.getCustomerEmail() == null || !request.getCustomerEmail().contains("@")) {
            errors.add("Valid customer email is required");
        }
        
        if (request.getItems() == null || request.getItems().isEmpty()) {
            errors.add("Order must contain at least one item");
        }
        
        if (!errors.isEmpty()) {
            response.put("errors", errors);
            return ResponseEntity.badRequest().body(response);
        }
        
        // Create new order
        Order newOrder = new Order(nextOrderId++, request.getCustomerEmail(), OrderStatus.PENDING);
        
        // Add items
        for (CreateOrderRequest.OrderItemRequest itemRequest : request.getItems()) {
            if (itemRequest.getQuantity() <= 0 || itemRequest.getUnitPrice() <= 0) {
                errors.add("Invalid item: " + itemRequest.getProductName());
                continue;
            }
            
            OrderItem item = new OrderItem(
                    itemRequest.getProductId(),
                    itemRequest.getProductName(),
                    itemRequest.getQuantity(),
                    itemRequest.getUnitPrice()
            );
            newOrder.addItem(item);
        }
        
        if (!errors.isEmpty()) {
            response.put("errors", errors);
            return ResponseEntity.badRequest().body(response);
        }
        
        // Calculate totals
        newOrder.calculateTotals();
        orderDatabase.put(newOrder.getId(), newOrder);
        
        response.put("message", "Order created successfully");
        response.put("order", newOrder);
        response.put("estimatedDelivery", calculateEstimatedDelivery(newOrder));
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * PUT /api/v1/orders/{id}/status
     * 
     * CONCEPT: STATE TRANSITION with business rules
     * 
     * LAYMAN EXPLANATION:
     * "Change the order status (like from 'processing' to 'shipped'), 
     * but only allow valid transitions - you can't ship a cancelled order!"
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updateOrderStatus(
            @PathVariable Long id, 
            @RequestBody StatusUpdateRequest request) {
        
        Order order = orderDatabase.get(id);
        Map<String, Object> response = new HashMap<>();
        
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            response.put("error", "Invalid status: " + request.getStatus());
            response.put("validStatuses", Arrays.toString(OrderStatus.values()));
            return ResponseEntity.badRequest().body(response);
        }
        
        // Business rules for status transitions
        OrderStatus currentStatus = order.getStatus();
        if (!isValidStatusTransition(currentStatus, newStatus)) {
            response.put("error", "Invalid status transition from " + currentStatus + " to " + newStatus);
            response.put("currentStatus", currentStatus);
            response.put("allowedTransitions", getAllowedTransitions(currentStatus));
            return ResponseEntity.badRequest().body(response);
        }
        
        OrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);
        order.addStatusHistory(oldStatus, newStatus, request.getReason());
        
        orderDatabase.put(id, order);
        
        response.put("message", "Order status updated successfully");
        response.put("order", order);
        response.put("statusChange", Map.of(
                "from", oldStatus,
                "to", newStatus,
                "reason", request.getReason()
        ));
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/orders/{id}/cancel
     * 
     * CONCEPT: BUSINESS ACTION with conditions
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<Map<String, Object>> cancelOrder(@PathVariable Long id, @RequestBody CancelOrderRequest request) {
        Order order = orderDatabase.get(id);
        Map<String, Object> response = new HashMap<>();
        
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Check if order can be cancelled
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            response.put("error", "Cannot cancel order that has been shipped or delivered");
            response.put("currentStatus", order.getStatus());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }
        
        if (order.getStatus() == OrderStatus.CANCELLED) {
            response.put("error", "Order is already cancelled");
            return ResponseEntity.badRequest().body(response);
        }
        
        OrderStatus oldStatus = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        order.addStatusHistory(oldStatus, OrderStatus.CANCELLED, request.getReason());
        
        orderDatabase.put(id, order);
        
        response.put("message", "Order cancelled successfully");
        response.put("order", order);
        response.put("refundAmount", order.getTotalAmount()); // In real app, calculate actual refund
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/orders/{id}/items
     * 
     * CONCEPT: SUB-RESOURCE access
     */
    @GetMapping("/{id}/items")
    public ResponseEntity<List<OrderItem>> getOrderItems(@PathVariable Long id) {
        Order order = orderDatabase.get(id);
        
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(order.getItems());
    }

    /**
     * GET /api/v1/orders/{id}/history
     * 
     * CONCEPT: AUDIT TRAIL
     */
    @GetMapping("/{id}/history")
    public ResponseEntity<List<Map<String, Object>>> getOrderHistory(@PathVariable Long id) {
        Order order = orderDatabase.get(id);
        
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(order.getStatusHistory());
    }

    /**
     * GET /api/v1/orders/reports/summary
     * 
     * CONCEPT: REPORTING endpoint with aggregated data
     */
    @GetMapping("/reports/summary")
    public ResponseEntity<Map<String, Object>> getOrdersSummary() {
        Collection<Order> allOrders = orderDatabase.values();
        
        Map<String, Object> summary = new HashMap<>();
        
        // Order counts by status
        Map<OrderStatus, Long> statusCounts = new HashMap<>();
        for (Order order : allOrders) {
            statusCounts.merge(order.getStatus(), 1L, Long::sum);
        }
        
        // Revenue calculations
        double totalRevenue = allOrders.stream().mapToDouble(Order::getTotalAmount).sum();
        double pendingRevenue = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .mapToDouble(Order::getTotalAmount).sum();
        
        // Average order value
        double avgOrderValue = allOrders.isEmpty() ? 0 : totalRevenue / allOrders.size();
        
        summary.put("orderCounts", statusCounts);
        summary.put("revenue", Map.of(
                "total", totalRevenue,
                "pending", pendingRevenue,
                "averageOrderValue", avgOrderValue
        ));
        summary.put("totalOrders", allOrders.size());
        
        return ResponseEntity.ok(summary);
    }

    // Helper methods
    private boolean isValidStatusTransition(OrderStatus from, OrderStatus to) {
        return switch (from) {
            case PENDING -> to == OrderStatus.PROCESSING || to == OrderStatus.CANCELLED;
            case PROCESSING -> to == OrderStatus.SHIPPED || to == OrderStatus.CANCELLED;
            case SHIPPED -> to == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false; // Terminal states
        };
    }

    private List<OrderStatus> getAllowedTransitions(OrderStatus currentStatus) {
        return switch (currentStatus) {
            case PENDING -> List.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED);
            case PROCESSING -> List.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED);
            case SHIPPED -> List.of(OrderStatus.DELIVERED);
            case DELIVERED, CANCELLED -> List.of(); // No further transitions
        };
    }

    private String calculateEstimatedDelivery(Order order) {
        return switch (order.getStatus()) {
            case PENDING -> "3-5 business days after processing";
            case PROCESSING -> "2-4 business days";
            case SHIPPED -> "1-2 business days";
            case DELIVERED -> "Delivered";
            case CANCELLED -> "N/A - Order cancelled";
        };
    }

    // DTOs and Enums
    public enum OrderStatus {
        PENDING, PROCESSING, SHIPPED, DELIVERED, CANCELLED
    }

    public static class CreateOrderRequest {
        private String customerEmail;
        private List<OrderItemRequest> items;

        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
        
        public List<OrderItemRequest> getItems() { return items; }
        public void setItems(List<OrderItemRequest> items) { this.items = items; }

        public static class OrderItemRequest {
            private Long productId;
            private String productName;
            private int quantity;
            private double unitPrice;

            public Long getProductId() { return productId; }
            public void setProductId(Long productId) { this.productId = productId; }
            
            public String getProductName() { return productName; }
            public void setProductName(String productName) { this.productName = productName; }
            
            public int getQuantity() { return quantity; }
            public void setQuantity(int quantity) { this.quantity = quantity; }
            
            public double getUnitPrice() { return unitPrice; }
            public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
        }
    }

    public static class StatusUpdateRequest {
        private String status;
        private String reason;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class CancelOrderRequest {
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    // Entity classes
    public static class Order {
        private Long id;
        private String customerEmail;
        private OrderStatus status;
        private LocalDateTime orderDate;
        private List<OrderItem> items;
        private double subtotal;
        private double tax;
        private double totalAmount;
        private List<Map<String, Object>> statusHistory;

        public Order() {
            this.items = new ArrayList<>();
            this.statusHistory = new ArrayList<>();
        }

        public Order(Long id, String customerEmail, OrderStatus status) {
            this();
            this.id = id;
            this.customerEmail = customerEmail;
            this.status = status;
            this.orderDate = LocalDateTime.now();
        }

        public void addItem(OrderItem item) {
            this.items.add(item);
        }

        public void calculateTotals() {
            this.subtotal = items.stream().mapToDouble(OrderItem::getLineTotal).sum();
            this.tax = this.subtotal * 0.08; // 8% tax
            this.totalAmount = this.subtotal + this.tax;
        }

        public void addStatusHistory(OrderStatus from, OrderStatus to, String reason) {
            Map<String, Object> historyEntry = new HashMap<>();
            historyEntry.put("from", from);
            historyEntry.put("to", to);
            historyEntry.put("reason", reason);
            historyEntry.put("timestamp", LocalDateTime.now());
            this.statusHistory.add(historyEntry);
        }

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
        
        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }
        
        public LocalDateTime getOrderDate() { return orderDate; }
        public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
        
        public List<OrderItem> getItems() { return items; }
        public void setItems(List<OrderItem> items) { this.items = items; }
        
        public double getSubtotal() { return subtotal; }
        public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
        
        public double getTax() { return tax; }
        public void setTax(double tax) { this.tax = tax; }
        
        public double getTotalAmount() { return totalAmount; }
        public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
        
        public List<Map<String, Object>> getStatusHistory() { return statusHistory; }
        public void setStatusHistory(List<Map<String, Object>> statusHistory) { this.statusHistory = statusHistory; }
    }

    public static class OrderItem {
        private Long productId;
        private String productName;
        private int quantity;
        private double unitPrice;
        private double lineTotal;

        public OrderItem() {}

        public OrderItem(Long productId, String productName, int quantity, double unitPrice) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lineTotal = quantity * unitPrice;
        }

        public double getLineTotal() {
            return this.lineTotal;
        }

        // Getters and setters
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        
        public double getUnitPrice() { return unitPrice; }
        public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
        
        public void setLineTotal(double lineTotal) { this.lineTotal = lineTotal; }
    }
}
