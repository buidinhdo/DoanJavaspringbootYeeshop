package com.yeeshop.controller.api;

import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.yeeshop.dao.ICategoryDAO;
import com.yeeshop.dao.IOrderDAO;
import com.yeeshop.dao.IProductDAO;
import com.yeeshop.dao.IReportDAO;
import com.yeeshop.dao.IUserDAO;
import com.yeeshop.entity.Category;
import com.yeeshop.entity.Order;
import com.yeeshop.entity.Product;
import com.yeeshop.entity.User;

/**
 * API cho Android App - Admin Management
 * Trả về dữ liệu JSON cho các chức năng quản lý admin
 * URL Pattern: /api/v1/admin/{resource}/{action}
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminApiController {

    @Autowired
    IUserDAO userDAO;

    @Autowired
    IProductDAO productDAO;

    @Autowired
    IOrderDAO orderDAO;

    @Autowired
    ICategoryDAO categoryDAO;

    @Autowired
    IReportDAO reportDAO;

    @Autowired
    HttpSession session;

    @Autowired
    ServletContext app;

    // ==================== AUTHENTICATION ====================

    /**
     * POST /api/v1/admin/login
     * Admin đăng nhập
     */
    @PostMapping("/login")
    @Transactional(readOnly = true)
    public ResponseEntity<?> adminLogin(@RequestParam("id") String username,
                                       @RequestParam("pw") String password,
                                       @RequestParam(value = "rm", defaultValue = "false") boolean rememberMe) {
        try {
            User user = userDAO.findById(username);

            if (user == null) {
                return ResponseEntity.ok(createErrorResponse("Username or Password is incorrect !!!"));
            }

            if (!password.equals(user.getPassword())) {
                return ResponseEntity.ok(createErrorResponse("Password is incorrect"));
            }

            if (!user.getAdmin()) {
                return ResponseEntity.ok(createErrorResponse("Only Admin can login!"));
            }

            // Login successful
            session.setAttribute("user", user);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Admin login successful!");
            response.put("user", user);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/logout
     * Admin đăng xuất
     */
    @GetMapping("/logout")
    public ResponseEntity<?> adminLogout() {
        try {
            session.invalidate();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Logout successful!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== CATEGORY MANAGEMENT ====================

    /**
     * GET /api/v1/admin/category/list
     * Lấy danh sách tất cả danh mục
     */
    @GetMapping("/category/list")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listCategories() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<Category> categories = categoryDAO.findAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("categories", categories);
            response.put("totalCount", categories.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * POST /api/v1/admin/category/create
     * Tạo danh mục mới
     */
    @PostMapping("/category/create")
    @Transactional
    public ResponseEntity<?> createCategory(@RequestParam("name") String name,
                                           @RequestParam(value = "nameVN", required = false) String nameVN) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Category category = new Category();
            category.setName(name);
            category.setNameVN(nameVN != null ? nameVN : name);

            categoryDAO.create(category);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Category created successfully!");
            response.put("category", category);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * PUT /api/v1/admin/category/update/{id}
     * Cập nhật danh mục
     */
    @PutMapping("/category/update/{id}")
    @Transactional
    public ResponseEntity<?> updateCategory(@PathVariable("id") Integer id,
                                           @RequestParam("name") String name,
                                           @RequestParam(value = "nameVN", required = false) String nameVN) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Category category = categoryDAO.findById(id);
            if (category == null) {
                return ResponseEntity.notFound().build();
            }

            category.setName(name);
            category.setNameVN(nameVN != null ? nameVN : name);
            categoryDAO.update(category);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Category updated successfully!");
            response.put("category", category);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * DELETE /api/v1/admin/category/delete/{id}
     * Xóa danh mục
     */
    @DeleteMapping("/category/delete/{id}")
    @Transactional
    public ResponseEntity<?> deleteCategory(@PathVariable("id") Integer id) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            categoryDAO.delete(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Category deleted successfully!");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== PRODUCT MANAGEMENT ====================

    /**
     * GET /api/v1/admin/product/list
     * Lấy danh sách tất cả sản phẩm
     */
    @GetMapping("/product/list")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listProducts() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<Product> products = productDAO.findAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("products", products);
            response.put("totalCount", products.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/product/{id}
     * Lấy chi tiết sản phẩm
     */
    @GetMapping("/product/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getProductDetail(@PathVariable("id") Integer id) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Product product = productDAO.findById(id);
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("product", product);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * POST /api/v1/admin/product/create
     * Tạo sản phẩm mới
     */
    @PostMapping("/product/create")
    @Transactional
    public ResponseEntity<?> createProduct(@RequestParam("name") String name,
                                          @RequestParam("unitPrice") String unitPrice,
                                          @RequestParam("quantity") Integer quantity,
                                          @RequestParam("categoryId") Integer categoryId,
                                          @RequestParam(value = "description", required = false) String description,
                                          @RequestParam(value = "discount", defaultValue = "0") Double discount,
                                          @RequestParam(value = "image_file", required = false) MultipartFile imageFile) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Product product = new Product();
            product.setName(name);
            product.setQuantity(quantity);
            product.setDescription(description);
            product.setProductDate(new Date());
            product.setAvailable(true);
            product.setDiscount(discount);
            product.setViewCount(0);
            product.setSpecial(false);

            // Parse price
            NumberFormat format = NumberFormat.getInstance(Locale.GERMAN);
            Double price = format.parse(unitPrice).doubleValue();
            product.setUnitPrice(price);

            // Set category
            Category category = categoryDAO.findById(categoryId);
            if (category != null) {
                product.setCategory(category);
            }

            // Handle image upload
            if (imageFile != null && !imageFile.isEmpty()) {
                String filename = imageFile.getOriginalFilename();
                product.setImage(filename);
                String path = "C:\\yeeshop\\products\\" + filename;
                imageFile.transferTo(new File(path));
            } else {
                product.setImage("default-product.png");
            }

            productDAO.create(product);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Product created successfully!");
            response.put("product", product);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * PUT /api/v1/admin/product/update/{id}
     * Cập nhật sản phẩm
     */
    @PutMapping("/product/update/{id}")
    @Transactional
    public ResponseEntity<?> updateProduct(@PathVariable("id") Integer id,
                                          @RequestParam("name") String name,
                                          @RequestParam("unitPrice") String unitPrice,
                                          @RequestParam("quantity") Integer quantity,
                                          @RequestParam("categoryId") Integer categoryId,
                                          @RequestParam(value = "description", required = false) String description,
                                          @RequestParam(value = "discount", required = false) Double discount,
                                          @RequestParam(value = "available", defaultValue = "true") Boolean available,
                                          @RequestParam(value = "special", defaultValue = "false") Boolean special,
                                          @RequestParam(value = "image_file", required = false) MultipartFile imageFile) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Product product = productDAO.findById(id);
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            product.setName(name);
            product.setQuantity(quantity);
            product.setDescription(description);
            product.setAvailable(available);
            if (discount != null) {
                product.setDiscount(discount);
            }
            product.setSpecial(special);

            // Parse price
            NumberFormat format = NumberFormat.getInstance(Locale.GERMAN);
            Double price = format.parse(unitPrice).doubleValue();
            product.setUnitPrice(price);

            // Update category
            Category category = categoryDAO.findById(categoryId);
            if (category != null) {
                product.setCategory(category);
            }

            // Handle image upload
            if (imageFile != null && !imageFile.isEmpty()) {
                String filename = imageFile.getOriginalFilename();
                product.setImage(filename);
                String path = "C:\\yeeshop\\products\\" + filename;
                imageFile.transferTo(new File(path));
            }

            productDAO.update(product);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Product updated successfully!");
            response.put("product", product);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * DELETE /api/v1/admin/product/delete/{id}
     * Xóa sản phẩm
     */
    @DeleteMapping("/product/delete/{id}")
    @Transactional
    public ResponseEntity<?> deleteProduct(@PathVariable("id") Integer id) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            productDAO.delete(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Product deleted successfully!");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== USER MANAGEMENT ====================

    /**
     * GET /api/v1/admin/user/list
     * Lấy danh sách tất cả người dùng
     */
    @GetMapping("/user/list")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listUsers() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<User> users = userDAO.findAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("users", users);
            response.put("totalCount", users.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/user/{id}
     * Lấy thông tin chi tiết người dùng
     */
    @GetMapping("/user/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getUserDetail(@PathVariable("id") String userId) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            User targetUser = userDAO.findById(userId);
            if (targetUser == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("user", targetUser);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * POST /api/v1/admin/user/create
     * Tạo người dùng mới
     */
    @PostMapping("/user/create")
    @Transactional
    public ResponseEntity<?> createUser(@RequestParam("id") String userId,
                                       @RequestParam("fullname") String fullname,
                                       @RequestParam("email") String email,
                                       @RequestParam("telephone") String telephone,
                                       @RequestParam("password") String password,
                                       @RequestParam(value = "admin", defaultValue = "false") Boolean isAdmin,
                                       @RequestParam(value = "photo_file", required = false) MultipartFile photoFile) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            // Check if user already exists
            User existingUser = userDAO.findById(userId);
            if (existingUser != null) {
                return ResponseEntity.ok(createErrorResponse("User ID already exists!"));
            }

            User newUser = new User();
            newUser.setId(userId);
            newUser.setFullname(fullname);
            newUser.setEmail(email);
            newUser.setTelephone(telephone);
            newUser.setPassword(password);
            newUser.setAdmin(isAdmin);
            newUser.setActivated(true);

            // Handle photo upload
            if (photoFile != null && !photoFile.isEmpty()) {
                String filename = photoFile.getOriginalFilename();
                newUser.setPhoto(filename);
                String path = new File("src\\main\\resources\\static\\image\\customer").getAbsolutePath() + "\\" + filename;
                photoFile.transferTo(new File(path));
            } else {
                newUser.setPhoto("user.png");
            }

            userDAO.create(newUser);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "User created successfully!");
            response.put("user", newUser);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * PUT /api/v1/admin/user/update/{id}
     * Cập nhật thông tin người dùng
     */
    @PutMapping("/user/update/{id}")
    @Transactional
    public ResponseEntity<?> updateUser(@PathVariable("id") String userId,
                                       @RequestParam("fullname") String fullname,
                                       @RequestParam("email") String email,
                                       @RequestParam("telephone") String telephone,
                                       @RequestParam(value = "activated", required = false) Boolean activated,
                                       @RequestParam(value = "admin", required = false) Boolean isAdmin,
                                       @RequestParam(value = "photo_file", required = false) MultipartFile photoFile) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            User targetUser = userDAO.findById(userId);
            if (targetUser == null) {
                return ResponseEntity.notFound().build();
            }

            targetUser.setFullname(fullname);
            targetUser.setEmail(email);
            targetUser.setTelephone(telephone);
            if (activated != null) {
                targetUser.setActivated(activated);
            }
            if (isAdmin != null) {
                targetUser.setAdmin(isAdmin);
            }

            // Handle photo upload
            if (photoFile != null && !photoFile.isEmpty()) {
                String filename = photoFile.getOriginalFilename();
                targetUser.setPhoto(filename);
                String path = new File("src\\main\\resources\\static\\image\\customer").getAbsolutePath() + "\\" + filename;
                photoFile.transferTo(new File(path));
            }

            userDAO.update(targetUser);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "User updated successfully!");
            response.put("user", targetUser);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * DELETE /api/v1/admin/user/delete/{id}
     * Xóa người dùng
     */
    @DeleteMapping("/user/delete/{id}")
    @Transactional
    public ResponseEntity<?> deleteUser(@PathVariable("id") String userId) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            userDAO.delete(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "User deleted successfully!");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== ORDER MANAGEMENT ====================

    /**
     * GET /api/v1/admin/order/list
     * Lấy danh sách tất cả đơn hàng (có thể filter theo status)
     */
    @GetMapping("/order/list")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listOrders(@RequestParam(value = "status", required = false) Integer status) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            List<Order> orders = orderDAO.findAllNew();
            
            // Filter by status if provided
            if (status != null) {
                orders.removeIf(o -> !o.getStatus().equals(status));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orders", orders);
            response.put("totalCount", orders.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/order/{id}
     * Lấy chi tiết đơn hàng
     */
    @GetMapping("/order/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOrderDetail(@PathVariable("id") Integer orderId) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Order order = orderDAO.findByIdNew(orderId);
            if (order == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("order", order);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * PUT /api/v1/admin/order/update/{id}
     * Cập nhật đơn hàng (amount, status, description)
     */
    @PutMapping("/order/update/{id}")
    @Transactional
    public ResponseEntity<?> updateOrder(@PathVariable("id") Integer orderId,
                                        @RequestParam(value = "amount", required = false) String amount,
                                        @RequestParam(value = "status", required = false) Integer status,
                                        @RequestParam(value = "description", required = false) String description) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Order order = orderDAO.findByIdNew(orderId);
            if (order == null) {
                return ResponseEntity.notFound().build();
            }

            // Update amount if provided
            if (amount != null && !amount.isEmpty()) {
                NumberFormat format = NumberFormat.getInstance(Locale.GERMAN);
                Double newAmount = format.parse(amount).doubleValue();
                order.setAmount(newAmount);
            }
            
            // Update status if provided
            if (status != null) {
                order.setStatus(status);
            }
            
            // Update description if provided
            if (description != null && !description.isEmpty()) {
                order.setDescription(description);
            }

            orderDAO.update(order);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order updated successfully!");
            response.put("order", order);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * DELETE /api/v1/admin/order/delete/{id}
     * Xóa đơn hàng
     */
    @DeleteMapping("/order/delete/{id}")
    @Transactional
    public ResponseEntity<?> deleteOrder(@PathVariable("id") Integer orderId) {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            orderDAO.delete(orderId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order deleted successfully!");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== REPORTS & STATISTICS ====================

    /**
     * GET /api/v1/admin/report/inventory-by-category
     * Lấy báo cáo tồn kho theo danh mục
     */
    @GetMapping("/report/inventory-by-category")
    @Transactional(readOnly = true)
    public ResponseEntity<?> inventoryByCategory() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.inventory());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/report/revenue-by-category
     * Lấy báo cáo doanh thu theo danh mục
     */
    @GetMapping("/report/revenue-by-category")
    @Transactional(readOnly = true)
    public ResponseEntity<?> revenueByCategory() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.revenueByCategory());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/report/revenue-by-customer
     * Lấy báo cáo doanh thu theo khách hàng
     */
    @GetMapping("/report/revenue-by-customer")
    @Transactional(readOnly = true)
    public ResponseEntity<?> revenueByCustomer() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.revenueByCustomer());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/report/revenue-by-month
     * Lấy báo cáo doanh thu theo tháng
     */
    @GetMapping("/report/revenue-by-month")
    @Transactional(readOnly = true)
    public ResponseEntity<?> revenueByMonth() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.revenueByMonth());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/report/revenue-by-quarter
     * Lấy báo cáo doanh thu theo quý
     */
    @GetMapping("/report/revenue-by-quarter")
    @Transactional(readOnly = true)
    public ResponseEntity<?> revenueByQuarter() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.revenueByQuarter());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/report/revenue-by-year
     * Lấy báo cáo doanh thu theo năm
     */
    @GetMapping("/report/revenue-by-year")
    @Transactional(readOnly = true)
    public ResponseEntity<?> revenueByYear() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", reportDAO.revenueByYear());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    /**
     * GET /api/v1/admin/dashboard
     * Lấy dữ liệu tổng quát cho dashboard (chỉ thống kê, không load lazy relationships)
     */
    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getDashboardData() {
        try {
            User user = (User) session.getAttribute("user");
            if (!isAdmin(user)) {
                return ResponseEntity.status(401).body(createErrorResponse("Unauthorized"));
            }

            // Get total counts only (avoid lazy loading issues)
            List<User> users = userDAO.findAll();
            List<Product> products = productDAO.findAll();
            List<Order> orders = orderDAO.findAll();
            List<Category> categories = categoryDAO.findAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("totalUsers", users.size());
            response.put("totalProducts", products.size());
            response.put("totalOrders", orders.size());
            response.put("totalCategories", categories.size());
            
            // Return only summary statistics without full objects to avoid Lazy Initialization errors
            Map<String, Object> stats = new HashMap<>();
            stats.put("users", users.size());
            stats.put("products", products.size());
            stats.put("orders", orders.size());
            stats.put("categories", categories.size());
            response.put("statistics", stats);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        }
    }

    // ==================== HELPER METHODS ====================

    /**
     * Kiểm tra xem người dùng có phải là admin không
     */
    private boolean isAdmin(User user) {
        return user != null && user.getAdmin();
    }

    /**
     * Tạo error response
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}
