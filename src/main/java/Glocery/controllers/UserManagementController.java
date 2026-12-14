package Glocery.controllers;

import Glocery.services.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserManagementController {

    private final UserService userService;

    public UserManagementController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String users(@RequestParam(value = "q", required = false) String q,
                        Authentication authentication,
                        Model model) {
        model.addAttribute("users", userService.getUsers(q));
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalUsers", userService.getTotalUsers());
        model.addAttribute("activeUsers", userService.getActiveUsers());
        model.addAttribute("inactiveUsers", userService.getInactiveUsers());
        model.addAttribute("adminUsers", userService.getAdminUsers());
        model.addAttribute("staffUsers", userService.getStaffUsers());
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("activePage", "users");
        return "users";
    }

    @PostMapping
    public String addUser(@RequestParam String fullName,
                          @RequestParam String username,
                          @RequestParam String email,
                          @RequestParam String password,
                          @RequestParam(defaultValue = "STAFF") String role,
                          @RequestParam(defaultValue = "ACTIVE") String status,
                          RedirectAttributes redirectAttributes) {
        try {
            userService.createUser(fullName, username, email, password, role, status);
            redirectAttributes.addFlashAttribute("successMessage", "User added successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/update")
    public String updateUser(@PathVariable Long id,
                             @RequestParam String fullName,
                             @RequestParam String username,
                             @RequestParam String email,
                             @RequestParam String role,
                             @RequestParam String status,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.updateUser(id, fullName, username, email, role, status);
            redirectAttributes.addFlashAttribute("successMessage", "User updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/toggle")
    public String toggleStatus(@PathVariable Long id,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        try {
            var user = userService.toggleStatus(id, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account " + user.getUsername() + " is now " + user.getStatus() + ".");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam String role,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            var user = userService.changeRole(id, role, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    user.getUsername() + " is now a " + user.getRole() + ".");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id,
                                @RequestParam String password,
                                RedirectAttributes redirectAttributes) {
        try {
            userService.resetPassword(id, password);
            redirectAttributes.addFlashAttribute("successMessage", "Password reset successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.deleteManagedUser(id, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users";
    }
}
