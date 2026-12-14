package Glocery.controllers;

import Glocery.services.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public String products(@RequestParam(value = "q", required = false) String q, Model model) {
        model.addAttribute("products", productService.getProducts(q));
        model.addAttribute("categories", productService.getCategoriesForSelect());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalProducts", productService.getTotalProducts());
        model.addAttribute("activeProducts", productService.getActiveProducts());
        model.addAttribute("activePage", "products");
        return "products";
    }

    @PostMapping
    public String addProduct(@RequestParam String name,
                             @RequestParam String sku,
                             @RequestParam(required = false) String barcode,
                             @RequestParam Long categoryId,
                             @RequestParam String price,
                             @RequestParam(defaultValue = "ACTIVE") String status,
                             RedirectAttributes redirectAttributes) {
        try {
            productService.createProduct(name, sku, barcode, categoryId, price, status);
            redirectAttributes.addFlashAttribute("successMessage", "Product added successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/products";
    }

    @PostMapping("/{id}/update")
    public String updateProduct(@PathVariable Long id,
                                @RequestParam String name,
                                @RequestParam String sku,
                                @RequestParam(required = false) String barcode,
                                @RequestParam Long categoryId,
                                @RequestParam String price,
                                @RequestParam(defaultValue = "ACTIVE") String status,
                                RedirectAttributes redirectAttributes) {
        try {
            productService.updateProduct(id, name, sku, barcode, categoryId, price, status);
            redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/products";
    }

    @PostMapping("/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            productService.deleteProduct(id);
            redirectAttributes.addFlashAttribute("successMessage", "Product deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/products";
    }
}
