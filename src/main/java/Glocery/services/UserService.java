package Glocery.services;

import Glocery.model.User;
import Glocery.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class UserService {

    public static final Set<String> ROLES = Set.of("ADMIN", "STAFF", "USER");
    public static final Set<String> STATUSES = Set.of("ACTIVE", "INACTIVE");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<User> getUsers(String query) {
        if (query == null || query.isBlank()) {
            return userRepository.findAllByOrderByCreatedAtDesc();
        }
        String q = query.trim();
        return userRepository
                .findByFullNameContainingIgnoreCaseOrUsernameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByCreatedAtDesc(q, q, q);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
    }

    public void deleteUser(Long id) {
        User user = getUserById(id);
        userRepository.delete(user);
    }

    public boolean usernameExists(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }

    public long getTotalUsers() {
        return userRepository.count();
    }

    public long getActiveUsers() {
        return userRepository.countByStatusIgnoreCase("ACTIVE");
    }

    public long getInactiveUsers() {
        return userRepository.countByStatusIgnoreCase("INACTIVE");
    }

    public long getAdminUsers() {
        return userRepository.countByRoleIgnoreCase("ADMIN");
    }

    public long getStaffUsers() {
        return userRepository.countByRoleIgnoreCase("STAFF");
    }

    // ---- Management operations (Stage 20) ----

    public User createUser(String fullName, String username, String email, String password,
                           String role, String status) {
        String name = require(fullName, "Full name");
        String uname = require(username, "Username");
        String mail = require(email, "Email");
        String pass = require(password, "Password");

        validatePasswordStrength(pass);
        if (userRepository.existsByUsername(uname)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(mail)) {
            throw new IllegalArgumentException("Email already exists");
        }

        User user = new User();
        user.setFullName(name);
        user.setUsername(uname);
        user.setEmail(mail);
        user.setPassword(passwordEncoder.encode(pass));
        user.setRole(normalizeRole(role));
        user.setStatus(normalizeStatus(status));
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public User updateUser(Long id, String fullName, String username, String email,
                           String role, String status) {
        User user = getUserById(id);
        String name = require(fullName, "Full name");
        String uname = require(username, "Username");
        String mail = require(email, "Email");

        if (userRepository.existsByUsernameAndIdNot(uname, id)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailAndIdNot(mail, id)) {
            throw new IllegalArgumentException("Email already exists");
        }

        user.setFullName(name);
        user.setUsername(uname);
        user.setEmail(mail);
        user.setRole(normalizeRole(role));
        user.setStatus(normalizeStatus(status));
        return userRepository.save(user);
    }

    public void resetPassword(Long id, String newPassword) {
        String pass = require(newPassword, "Password");
        validatePasswordStrength(pass);
        User user = getUserById(id);
        user.setPassword(passwordEncoder.encode(pass));
        userRepository.save(user);
    }

    public User updateProfile(String username, String fullName, String email) {
        User user = getUserByUsername(username);
        String name = require(fullName, "Full name");
        String mail = require(email, "Email");
        if (!isValidEmail(mail)) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        if (userRepository.existsByEmailAndIdNot(mail, user.getId())) {
            throw new IllegalArgumentException("Email is already used by another account");
        }
        user.setFullName(name);
        user.setEmail(mail);
        return userRepository.save(user);
    }

    public void changePassword(String username, String currentPassword, String newPassword, String confirmPassword) {
        User user = getUserByUsername(username);
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Current password is required");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        String pass = require(newPassword, "New password");
        if (!pass.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation do not match");
        }
        if (pass.equals(currentPassword)) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }
        validatePasswordStrength(pass);
        user.setPassword(passwordEncoder.encode(pass));
        userRepository.save(user);
    }

    public User toggleStatus(Long id, String actingUsername) {
        User user = getUserById(id);
        if (user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new IllegalArgumentException("You cannot activate or deactivate your own account");
        }
        boolean activating = !"ACTIVE".equalsIgnoreCase(user.getStatus());
        if (!activating && isAdmin(user) && getAdminUsers() <= 1) {
            throw new IllegalArgumentException("Cannot deactivate the last active administrator");
        }
        user.setStatus(activating ? "ACTIVE" : "INACTIVE");
        return userRepository.save(user);
    }

    public User changeRole(Long id, String role, String actingUsername) {
        User user = getUserById(id);
        String newRole = normalizeRole(role);
        if (user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new IllegalArgumentException("You cannot change your own role");
        }
        if (isAdmin(user) && !"ADMIN".equals(newRole) && getAdminUsers() <= 1) {
            throw new IllegalArgumentException("Cannot remove the last administrator role");
        }
        user.setRole(newRole);
        return userRepository.save(user);
    }

    public void deleteManagedUser(Long id, String actingUsername) {
        User user = getUserById(id);
        if (user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new IllegalArgumentException("You cannot delete your own account");
        }
        if (isAdmin(user) && getAdminUsers() <= 1) {
            throw new IllegalArgumentException("Cannot delete the last administrator");
        }
        userRepository.delete(user);
    }

    private boolean isAdmin(User user) {
        return user.getRole() != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }

    private String normalizeRole(String role) {
        String r = require(role, "Role").toUpperCase();
        if (!ROLES.contains(r)) {
            throw new IllegalArgumentException("Invalid role. Allowed: ADMIN, STAFF, USER");
        }
        return r;
    }

    private String normalizeStatus(String status) {
        String s = require(status, "Status").toUpperCase();
        if (!STATUSES.contains(s)) {
            throw new IllegalArgumentException("Invalid status. Allowed: ACTIVE, INACTIVE");
        }
        return s;
    }

    private void validatePasswordStrength(String password) {
        if (password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Password must contain at least one letter and one number");
        }
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    private String require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}
