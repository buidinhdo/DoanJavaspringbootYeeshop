package com.yeeshop.controller.api;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.mail.MessagingException;
import javax.servlet.ServletContext;
import javax.servlet.http.Cookie;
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
import org.springframework.web.multipart.MultipartFile;

import com.yeeshop.dao.IUserDAO;
import com.yeeshop.entity.User;
import com.yeeshop.service.CookieService;
import com.yeeshop.service.MailService;

/**
 * API cho Android App - User Authentication & Management
 * Trả về dữ liệu JSON thay vì view HTML
 */
@RestController
@RequestMapping("/api/v1/user")
public class UserApiController {

    @Autowired
    IUserDAO userDAO;

    @Autowired
    HttpSession session;

    @Autowired
    CookieService cookieService;

    @Autowired
    ServletContext app;

    @Autowired
    MailService mailer;

    /**
     * POST /api/v1/user/login
     * Đăng nhập người dùng
     */
    @PostMapping("/login")
    @Transactional(readOnly = true)
    public ResponseEntity<?> login(@RequestParam("id") String userId, @RequestParam("pw") String password,
                                   @RequestParam(value = "rm", defaultValue = "false") boolean rememberMe) {
        try {
            User user = userDAO.findById(userId);
            
            if (user == null) {
                return ResponseEntity.ok(createResponse(false, "Username or Password is not correct !!!"));
            }
            
            if (!password.equals(user.getPassword())) {
                return ResponseEntity.ok(createResponse(false, "Password is not correct !"));
            }
            
            if (!user.getActivated()) {
                return ResponseEntity.ok(createResponse(false, "Your account is not activated!"));
            }
            
            if (user.getAdmin()) {
                return ResponseEntity.ok(createResponse(false, "Your account don't have permission!"));
            }

            // Login successful
            session.setAttribute("user", user);
            
            if (rememberMe) {
                cookieService.create("userid", user.getId(), 30);
                cookieService.create("pass", user.getPassword(), 30);
            } else {
                cookieService.delete("userid");
                cookieService.delete("pass");
            }

            LoginResponse response = new LoginResponse();
            response.setSuccess(true);
            response.setMessage("Login successful!");
            response.setUser(user);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * POST /api/v1/user/register
     * Đăng ký tài khoản mới
     */
    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(@RequestParam("id") String userId,
                                      @RequestParam("fullname") String fullname,
                                      @RequestParam("email") String email,
                                      @RequestParam("telephone") String telephone,
                                      @RequestParam("password") String password,
                                      @RequestParam("cpassword") String confirmPassword,
                                      @RequestParam(value = "photo_file", required = false) MultipartFile photoFile)
            throws IllegalStateException, IOException, MessagingException {
        try {
            // Check if passwords match
            if (!password.equals(confirmPassword)) {
                return ResponseEntity.ok(createResponse(false, "Password Confirm is not correct !!! Please try again."));
            }

            // Check if user already exists
            User existUser = userDAO.findById(userId);
            if (existUser != null) {
                return ResponseEntity.ok(createResponse(false, "This username has been used"));
            }

            // Create new user
            User newUser = new User();
            newUser.setId(userId);
            newUser.setFullname(fullname);
            newUser.setEmail(email);
            newUser.setTelephone(telephone);
            newUser.setPassword(password);
            newUser.setActivated(false);
            newUser.setAdmin(false);
            newUser.setActivated(true);

            // Handle photo upload
            if (photoFile != null && !photoFile.isEmpty()) {
                newUser.setPhoto(photoFile.getOriginalFilename());
                String path = new File("src\\main\\resources\\static\\image\\customer").getAbsolutePath() + "\\"
                        + photoFile.getOriginalFilename();
                photoFile.transferTo(new File(path));
            } else {
                newUser.setPhoto("user.png");
            }

            userDAO.create(newUser);

            // Note: Email activation can be implemented in MailService later
            // For now, account is activated immediately

            return ResponseEntity.ok(createResponse(true, "Register Successful. You can now login."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * GET /api/v1/user/logout
     * Đăng xuất
     */
    @GetMapping("/logout")
    public ResponseEntity<?> logout() {
        try {
            session.invalidate();
            return ResponseEntity.ok(createResponse(true, "Logout successful!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * GET /api/v1/user/profile
     * Lấy thông tin hồ sơ người dùng
     */
    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getUserProfile() {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createResponse(false, "Unauthorized"));
            }
            
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * POST /api/v1/user/update-profile
     * Cập nhật thông tin hồ sơ người dùng
     */
    @PostMapping("/update-profile")
    @Transactional
    public ResponseEntity<?> updateUserProfile(@RequestParam("fullname") String fullname,
                                               @RequestParam("email") String email,
                                               @RequestParam("telephone") String telephone,
                                               @RequestParam(value = "photo_file", required = false) MultipartFile photoFile)
            throws IllegalStateException, IOException {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createResponse(false, "Unauthorized"));
            }

            user.setFullname(fullname);
            user.setEmail(email);
            user.setTelephone(telephone);

            if (photoFile != null && !photoFile.isEmpty()) {
                user.setPhoto(photoFile.getOriginalFilename());
                String path = new File("src\\main\\resources\\static\\image\\customer").getAbsolutePath() + "\\" 
                        + photoFile.getOriginalFilename();
                photoFile.transferTo(new File(path));
            }

            userDAO.update(user);
            session.setAttribute("user", user);

            return ResponseEntity.ok(createResponse(true, "Profile updated successfully!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * POST /api/v1/user/change-password
     * Đổi mật khẩu
     */
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestParam("oldPassword") String oldPassword,
                                            @RequestParam("newPassword") String newPassword,
                                            @RequestParam("confirmPassword") String confirmPassword) {
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                return ResponseEntity.status(401).body(createResponse(false, "Unauthorized"));
            }

            if (!oldPassword.equals(user.getPassword())) {
                return ResponseEntity.ok(createResponse(false, "Old Password is incorrect!!!"));
            }

            if (!newPassword.equals(confirmPassword)) {
                return ResponseEntity.ok(createResponse(false, "Confirm Password doesn't match"));
            }

            user.setPassword(newPassword);
            userDAO.update(user);

            return ResponseEntity.ok(createResponse(true, "Password changed successfully!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    /**
     * GET /api/v1/user/activate/{id}
     * Kích hoạt tài khoản qua email
     */
    @GetMapping("/activate/{id}")
    public ResponseEntity<?> activateAccount(@PathVariable("id") String userId) {
        try {
            User user = userDAO.findById(userId);
            if (user == null) {
                return ResponseEntity.notFound().build();
            }

            user.setActivated(true);
            userDAO.update(user);

            return ResponseEntity.ok(createResponse(true, "Account activated successfully! You can now login."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createResponse(false, e.getMessage()));
        }
    }

    // ================== Response Classes ==================

    public static class LoginResponse {
        private boolean success;
        private String message;
        private User user;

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

        public User getUser() {
            return user;
        }

        public void setUser(User user) {
            this.user = user;
        }
    }

    private Map<String, Object> createResponse(boolean success, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        response.put("message", message);
        return response;
    }
}
