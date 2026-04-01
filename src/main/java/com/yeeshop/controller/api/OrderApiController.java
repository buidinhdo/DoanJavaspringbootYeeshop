package com.yeeshop.controller.api;

import java.text.NumberFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yeeshop.dao.IOrderDAO;
import com.yeeshop.dao.IOrderDetailDAO;
import com.yeeshop.dao.IProductDAO;
import com.yeeshop.entity.Order;
import com.yeeshop.entity.OrderDetail;
import com.yeeshop.entity.Product;
import com.yeeshop.entity.User;
import com.yeeshop.service.CartService;

/**
 * API cho Android App - Order
 * Trả về dữ liệu JSON thay vì view HTML
 */
@RestController
@RequestMapping("/api/v1/order")
public class OrderApiController {

    @Autowired
    HttpSession session;

    @Autowired
    IOrderDAO orderDAO;

    @Autowired
    IOrderDetailDAO orderDetailDAO;

    @Autowired
    IProductDAO productDAO;

    @Autowired
    CartService cartService;

    /**
     * GET /api/v1/order/history
     * Lấy lịch sử đơn hàng của người dùng
     */
    @GetMapping("/history")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOrderHistory() {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<Order> orders = orderDAO.findByUserNew(user);

            OrderHistoryResponse response = new OrderHistoryResponse();
            response.setOrders(orders);
            response.setCartCount(cartService.getCount());
            response.setCartAmount(cartService.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/order/detail/{id}
     * Lấy chi tiết đơn hàng
     */
    @Transactional(readOnly = true)
    @GetMapping("/detail/{id}")
    public ResponseEntity<?> getOrderDetail(@PathVariable("id") Integer orderId) {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Order order = orderDAO.findById(orderId);
            if (order == null) {
                return ResponseEntity.notFound().build();
            }

            List<OrderDetail> orderDetails = orderDetailDAO.findByOrder(order);

            OrderDetailResponse response = new OrderDetailResponse();
            response.setOrderId(order.getId());
            response.setAmount(order.getAmount());
            response.setOrderDetails(orderDetails);
            response.setCartCount(cartService.getCount());
            response.setCartAmount(cartService.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * POST /api/v1/order/checkout
     * Tạo đơn hàng mới từ giỏ hàng
     */
    @PostMapping("/checkout")
    @Transactional
    public ResponseEntity<?> checkout(@RequestParam("fullname") String fullname,
                                      @RequestParam("email") String email,
                                      @RequestParam("telephone") String telephone,
                                      @RequestParam("address") String address,
                                      @RequestParam("total") String totalAmount) {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            // Create new order
            Order order = new Order();
            order.setUser(user);
            order.setOrderDate(new java.util.Date());
            order.setRpeople(fullname); // Receiver people's name from form
            order.setTelephone(telephone);
            order.setAddress(address);
            order.setDescription("Email: " + email); // Store email in description field

            // Parse total amount
            NumberFormat format = NumberFormat.getInstance(Locale.GERMAN);
            Double amount = 0.0;
            try {
                amount = format.parse(totalAmount).doubleValue();
            } catch (ParseException e) {
                amount = Double.parseDouble(totalAmount.replace(",", "."));
            }
            order.setAmount(amount);
            order.setStatus(1); // Pending status

            // Create order details from cart
            Collection<Product> cartItems = cartService.getItems();
            List<OrderDetail> details = new ArrayList<>();

            for (Product product : cartItems) {
                OrderDetail detail = new OrderDetail();
                detail.setOrder(order);
                detail.setProduct(product);
                detail.setUnitprice(product.getUnitPrice());
                detail.setQuantity(product.getQuantity());
                detail.setDiscount(product.getDiscount());
                details.add(detail);
            }

            // Save order
            orderDAO.create(order, details);

            // Clear cart
            cartService.clear();

            CheckoutResponse response = new CheckoutResponse();
            response.setSuccess(true);
            response.setMessage("Order created successfully!");
            response.setOrder(order);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/order/items
     * Lấy danh sách sản phẩm đã mua
     */
    @GetMapping("/items")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOrderedItems() {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<Product> products = orderDAO.findItemsByUser(user);

            OrderItemsResponse response = new OrderItemsResponse();
            response.setItems(products);
            response.setCartCount(cartService.getCount());
            response.setCartAmount(cartService.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/order/cancel/{id}
     * Hủy đơn hàng
     */
    @GetMapping("/cancel/{id}")
    @Transactional
    public ResponseEntity<?> cancelOrder(@PathVariable("id") Integer orderId) {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Order order = orderDAO.findById(orderId);
            if (order == null) {
                return ResponseEntity.notFound().build();
            }

            if (order.getStatus() == 1) {
                order.setStatus(4); // Cancelled status
                orderDAO.update(order);

                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Cancel Successful Order #" + order.getId() + "! Thanks You Very Much!");

                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Cancel Order #" + order.getId()
                        + " failed because this order is delivering or delivered successful");

                return ResponseEntity.ok(response);
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ================== Response Classes ==================

    public static class OrderHistoryResponse {
        private List<Order> orders;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public List<Order> getOrders() {
            return orders;
        }

        public void setOrders(List<Order> orders) {
            this.orders = orders;
        }

        public Integer getCartCount() {
            return cartCount;
        }

        public void setCartCount(Integer cartCount) {
            this.cartCount = cartCount;
        }

        public Double getCartAmount() {
            return cartAmount;
        }

        public void setCartAmount(Double cartAmount) {
            this.cartAmount = cartAmount;
        }
    }

    public static class OrderDetailResponse {
        private Integer orderId;
        private Double amount;
        private List<OrderDetail> orderDetails;
        private Integer cartCount;
        private Double cartAmount;

        public Integer getOrderId() {
            return orderId;
        }

        public void setOrderId(Integer orderId) {
            this.orderId = orderId;
        }

        public Double getAmount() {
            return amount;
        }

        public void setAmount(Double amount) {
            this.amount = amount;
        }

        public List<OrderDetail> getOrderDetails() {
            return orderDetails;
        }

        public void setOrderDetails(List<OrderDetail> orderDetails) {
            this.orderDetails = orderDetails;
        }

        public Integer getCartCount() {
            return cartCount;
        }

        public void setCartCount(Integer cartCount) {
            this.cartCount = cartCount;
        }

        public Double getCartAmount() {
            return cartAmount;
        }

        public void setCartAmount(Double cartAmount) {
            this.cartAmount = cartAmount;
        }
    }
    public static class CheckoutResponse {
        private boolean success;
        private String message;
        private Order order;

        // Getters and Setters
        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public Order getOrder() {
            return order;
        }

        public void setOrder(Order order) {
            this.order = order;
        }
    }

    public static class OrderItemsResponse {
        private List<Product> items;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public List<Product> getItems() {
            return items;
        }

        public void setItems(List<Product> items) {
            this.items = items;
        }

        public Integer getCartCount() {
            return cartCount;
        }

        public void setCartCount(Integer cartCount) {
            this.cartCount = cartCount;
        }

        public Double getCartAmount() {
            return cartAmount;
        }

        public void setCartAmount(Double cartAmount) {
            this.cartAmount = cartAmount;
        }
    }

    private Map<String, String> createErrorResponse(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return error;
    }
}
