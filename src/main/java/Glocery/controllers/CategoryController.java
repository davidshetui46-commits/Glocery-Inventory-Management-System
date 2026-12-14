package Glocery.controllers;

import Glocery.services.CategoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String categories(@RequestParam(value = "q", required = false) String q, Model model) {
        model.addAttribute("categories", categoryService.getCategories(q));
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalCategories", categoryService.getTotalCategories());
        model.addAttribute("activeCategories", categoryService.getActiveCategories());
        model.addAttribute("activePage", "categories");
        return "categories";
    }

    @PostMapping
    public String addCategory(@RequestParam String name,
                              @RequestParam(required = false) String description,
                              @RequestParam(defaultValue = "ACTIVE") String status,
                              RedirectAttributes redirectAttributes) {
        try {
            categoryService.createCategory(name, description, status);
            redirectAttributes.addFlashAttribute("successMessage", "Category added successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/categories";
    }

    @PostMapping("/{id}/update")
    public String updateCategory(@PathVariable Long id,
                                 @RequestParam String name,
                                 @RequestParam(required = false) String description,
                                 @RequestParam(defaultValue = "ACTIVE") String status,
                                 RedirectAttributes redirectAttributes) {
        try {
            categoryService.updateCategory(id, name, description, status);
            redirectAttributes.addFlashAttribute("successMessage", "Category updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/categories";
    }

    @PostMapping("/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("successMessage", "Category deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/categories";
    }
}
