package com.yeeshop.controller.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.Cookie;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.transaction.annotation.Transactional;

import com.yeeshop.dao.ICategoryDAO;
import com.yeeshop.dao.IProductDAO;
import com.yeeshop.entity.Category;
import com.yeeshop.entity.Product;
import com.yeeshop.service.CartService;
import com.yeeshop.service.CookieService;

/**
 * API cho Android App - Product
 * Trả về dữ liệu JSON thay vì view HTML
 */
@RestController
@RequestMapping("/api/v1/product")
public class ProductApiController {

    @Autowired
    CartService cart;
    @Autowired
    ICategoryDAO categoryDAO;

    @Autowired
    IProductDAO productDAO;

    @Autowired
    CookieService cookieService;

    /**
     * GET /api/v1/product/{id}
     * Lấy chi tiết sản phẩm theo ID
     */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getProductDetail(@PathVariable("id") Integer id) {
        try {
            Product product = productDAO.findById(id);
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            // Get similar products
            List<Product> similarProducts = productDAO.findByCategoryId(product.getCategory().getId());

            // Increment view count
            product.setViewCount(product.getViewCount() + 1);
            productDAO.update(product);

            // Update viewed cookie
            Cookie viewed = cookieService.read("viewed");
            String value = id.toString();
            if (viewed != null) {
                value = viewed.getValue();
                value += "," + id.toString();
            }
            cookieService.create("viewed", value, 10);

            // Create response
            ProductDetailResponse response = new ProductDetailResponse();
            response.setProduct(product);
            response.setSimilarProducts(similarProducts);
            response.setCartCount(cart.getCount());
            response.setCartAmount(cart.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/product/category/{categoryId}
     * Lấy danh sách sản phẩm theo danh mục
     */
    @GetMapping("/category/{cid}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getProductsByCategory(@PathVariable("cid") Integer cid) {
        try {
            List<Category> categories = categoryDAO.findAll();
            Category category = null;
            List<Product> products;

            if (cid > 0) {
                for (Category cat : categories) {
                    if (cat.getId().equals(cid)) {
                        category = cat;
                        break;
                    }
                }
                products = productDAO.findByCategoryId(cid);
            } else {
                products = productDAO.findAll();
            }

            ProductListResponse response = new ProductListResponse();
            response.setCategory(category);
            response.setProducts(products);
            response.setCartCount(cart.getCount());
            response.setCartAmount(cart.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * POST /api/v1/product/search
     * Tìm kiếm sản phẩm theo từ khóa
     */
    @PostMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<?> searchProducts(@RequestParam("keywords") String keywords) {
        try {
            List<Product> products = productDAO.findByKeywords(keywords);

            ProductListResponse response = new ProductListResponse();
            response.setProducts(products);
            response.setCartCount(cart.getCount());
            response.setCartAmount(cart.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/product/wishlist/add/{id}
     * Thêm sản phẩm vào danh sách yêu thích
     */
    @GetMapping("/wishlist/add/{id}")
    public ResponseEntity<?> addToWishlist(@PathVariable("id") Integer id) {
        try {
            Cookie favo = cookieService.read("favo");
            String value = id.toString();
            if (favo != null) {
                value = favo.getValue();
                if (value.contains(id.toString())) {
                    return ResponseEntity.ok(createMessageResponse("Product already in wishlist"));
                }
                value += "," + id.toString();
            }
            cookieService.create("favo", value, 30);
            return ResponseEntity.ok(createMessageResponse("Product added to wishlist successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/product/wishlist
     * Lấy danh sách sản phẩm yêu thích
     */
    @GetMapping("/wishlist")
    public ResponseEntity<?> getWishlist() {
        try {
            Cookie favo = cookieService.read("favo");
            List<Product> wishlistProducts = null;
            
            if (favo != null) {
                String ids = favo.getValue();
                wishlistProducts = productDAO.findbyIds(ids);
            }

            WishlistResponse response = new WishlistResponse();
            response.setWishlistProducts(wishlistProducts);
            response.setCartCount(cart.getCount());
            response.setCartAmount(cart.getAmount());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ================== Response Classes ==================

    public static class ProductDetailResponse {
        private Product product;
        private List<Product> similarProducts;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public Product getProduct() {
            return product;
        }

        public void setProduct(Product product) {
            this.product = product;
        }

        public List<Product> getSimilarProducts() {
            return similarProducts;
        }

        public void setSimilarProducts(List<Product> similarProducts) {
            this.similarProducts = similarProducts;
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

    public static class ProductListResponse {
        private Category category;
        private List<Product> products;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public Category getCategory() {
            return category;
        }

        public void setCategory(Category category) {
            this.category = category;
        }

        public List<Product> getProducts() {
            return products;
        }

        public void setProducts(List<Product> products) {
            this.products = products;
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

    public static class WishlistResponse {
        private List<Product> wishlistProducts;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public List<Product> getWishlistProducts() {
            return wishlistProducts;
        }

        public void setWishlistProducts(List<Product> wishlistProducts) {
            this.wishlistProducts = wishlistProducts;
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

    private Map<String, String> createMessageResponse(String message) {
        Map<String, String> response = new HashMap<>();
        response.put("message", message);
        return response;
    }
}
