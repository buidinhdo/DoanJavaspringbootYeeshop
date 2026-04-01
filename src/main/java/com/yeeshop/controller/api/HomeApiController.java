package com.yeeshop.controller.api;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.yeeshop.dao.ICategoryDAO;
import com.yeeshop.dao.IProductDAO;
import com.yeeshop.entity.Category;
import com.yeeshop.entity.Product;
import com.yeeshop.service.CartService;

/**
 * API cho Android App - Home Screen
 * Trả về dữ liệu JSON thay vì view HTML
 */
@RestController
@RequestMapping("/api/v1/home")
public class HomeApiController {
    
    @Autowired
    CartService cart;
    @Autowired
    ICategoryDAO categoryDAO;

    @Autowired
    IProductDAO productDAO;

    /**
     * GET /api/v1/home
     * Lấy dữ liệu trang chủ (categories, special products, latest products, etc.)
     */
    @GetMapping
    @Transactional(readOnly = true)
    public HomeData getHomeData() {
        HomeData homeData = new HomeData();
        
        // All Categories
        List<Category> categories = categoryDAO.findAll();
        homeData.setCategories(categories);

        // Special Products
        List<Product> specialProducts = productDAO.findSpecialProducts();
        homeData.setSpecialProducts(specialProducts);

        // Latest products list
        List<Product> lastedProducts = productDAO.findLastestProducts();
        homeData.setLatestProducts(lastedProducts);

        // Top Viewed Product
        List<Product> topViewProducts = productDAO.findTopViewProducts();
        homeData.setTopViewedProducts(topViewProducts);
        
        // On Sale Product
        List<Product> onSaleProducts = productDAO.findOnsaleProducts();
        homeData.setOnSaleProducts(onSaleProducts);
        
        // Hot Sale Product
        List<Product> hotSaleProducts = productDAO.findHotSaleProduct();
        if (!hotSaleProducts.isEmpty()) {
            homeData.setHotSaleProduct(hotSaleProducts.get(0));
        }

        // Special Price Products
        List<Product> specialPriceProducts = productDAO.findSpecialPrice();
        homeData.setSpecialPriceProducts(specialPriceProducts);

        // Cart info
        homeData.setCartCount(cart.getCount());
        homeData.setCartAmount(cart.getAmount());

        return homeData;
    }

    /**
     * Data class for Home response
     */
    public static class HomeData {
        private List<Category> categories;
        private List<Product> specialProducts;
        private List<Product> latestProducts;
        private List<Product> topViewedProducts;
        private List<Product> onSaleProducts;
        private Product hotSaleProduct;
        private List<Product> specialPriceProducts;
        private Integer cartCount;
        private Double cartAmount;

        // Getters and Setters
        public List<Category> getCategories() {
            return categories;
        }

        public void setCategories(List<Category> categories) {
            this.categories = categories;
        }

        public List<Product> getSpecialProducts() {
            return specialProducts;
        }

        public void setSpecialProducts(List<Product> specialProducts) {
            this.specialProducts = specialProducts;
        }

        public List<Product> getLatestProducts() {
            return latestProducts;
        }

        public void setLatestProducts(List<Product> latestProducts) {
            this.latestProducts = latestProducts;
        }

        public List<Product> getTopViewedProducts() {
            return topViewedProducts;
        }

        public void setTopViewedProducts(List<Product> topViewedProducts) {
            this.topViewedProducts = topViewedProducts;
        }

        public List<Product> getOnSaleProducts() {
            return onSaleProducts;
        }

        public void setOnSaleProducts(List<Product> onSaleProducts) {
            this.onSaleProducts = onSaleProducts;
        }

        public Product getHotSaleProduct() {
            return hotSaleProduct;
        }

        public void setHotSaleProduct(Product hotSaleProduct) {
            this.hotSaleProduct = hotSaleProduct;
        }

        public List<Product> getSpecialPriceProducts() {
            return specialPriceProducts;
        }

        public void setSpecialPriceProducts(List<Product> specialPriceProducts) {
            this.specialPriceProducts = specialPriceProducts;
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
}
