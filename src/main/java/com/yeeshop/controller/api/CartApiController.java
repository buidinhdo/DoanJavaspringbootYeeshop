package com.yeeshop.controller.api;

import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.yeeshop.entity.User;
import com.yeeshop.service.CartService;

/**
 * API cho Android App - Cart
 * Trả về dữ liệu JSON thay vì view HTML
 */
@RestController
@RequestMapping("/api/v1/cart")
public class CartApiController {

    @Autowired
    CartService cart;

    @Autowired
    HttpSession session;

    /**
     * GET /api/v1/cart
     * Lấy thông tin giỏ hàng (items, count, amount)
     */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getCart() {
        User user = (User) session.getAttribute("user");
        if (user != null && user.getAdmin() || user == null) {
            return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("cartItems", cart.getItems());
        response.put("cartCount", cart.getCount());
        response.put("cartAmount", cart.getAmount());
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/v1/cart/add/{id}
     * Thêm sản phẩm vào giỏ hàng
     */
    @Transactional
    @GetMapping("/add/{id}")
    public ResponseEntity<?> cartAdd(@PathVariable("id") Integer id) {
        try {
            cart.add(id);
            Map<String, Object> response = new HashMap<>();
            response.put("cartCount", cart.getCount());
            response.put("cartAmount", cart.getAmount());
            response.put("message", "Product added to cart successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/cart/add2/{id}/{qty}
     * Thêm sản phẩm vào giỏ hàng với số lượng cụ thể
     */
    @GetMapping("/add2/{id}/{qty}")
    @Transactional
    public ResponseEntity<?> cartAddWithQty(@PathVariable("id") Integer id, @PathVariable("qty") Integer qty) {
        try {
            cart.add2(id, qty);
            Map<String, Object> response = new HashMap<>();
            response.put("cartCount", cart.getCount());
            response.put("cartAmount", cart.getAmount());
            response.put("message", "Product added to cart successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/cart/remove/{id}
     * Xóa sản phẩm khỏi giỏ hàng
     */
    @GetMapping("/remove/{id}")
    @Transactional
    public ResponseEntity<?> cartRemove(@PathVariable("id") Integer id) {
        try {
            cart.remove(id);
            Map<String, Object> response = new HashMap<>();
            response.put("cartCount", cart.getCount());
            response.put("cartAmount", cart.getAmount());
            response.put("message", "Product removed from cart successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/cart/update/{id}/{qty}
     * Cập nhật số lượng sản phẩm trong giỏ hàng
     */
    @GetMapping("/update/{id}/{qty}")
    @Transactional
    public ResponseEntity<?> cartUpdate(@PathVariable("id") Integer id, @PathVariable("qty") Integer qty) {
        try {
            cart.update(id, qty);
            Map<String, Object> response = new HashMap<>();
            response.put("cartCount", cart.getCount());
            response.put("cartAmount", cart.getAmount());
            response.put("message", "Cart updated successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/cart/clear
     * Xóa toàn bộ giỏ hàng
     */
    @GetMapping("/clear")
    @Transactional
    public ResponseEntity<?> clear() {
        try {
            cart.clear();
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Cart cleared successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    private Map<String, String> createErrorResponse(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return error;
    }
}
