package Glocery.controllers;

import Glocery.services.SupplierService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    public String suppliers(@RequestParam(value = "q", required = false) String q, Model model) {
        model.addAttribute("suppliers", supplierService.getSuppliers(q));
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalSuppliers", supplierService.getTotalSuppliers());
        model.addAttribute("activeSuppliers", supplierService.getActiveSuppliers());
        model.addAttribute("activePage", "suppliers");
        return "suppliers";
    }

    @PostMapping
    public String addSupplier(@RequestParam String name,
                              @RequestParam(required = false) String contactPerson,
                              @RequestParam(required = false) String phone,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String address,
                              @RequestParam(defaultValue = "ACTIVE") String status,
                              RedirectAttributes redirectAttributes) {
        try {
            supplierService.createSupplier(name, contactPerson, phone, email, address, status);
            redirectAttributes.addFlashAttribute("successMessage", "Supplier added successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/suppliers";
    }

    @PostMapping("/{id}/update")
    public String updateSupplier(@PathVariable Long id,
                                 @RequestParam String name,
                                 @RequestParam(required = false) String contactPerson,
                                 @RequestParam(required = false) String phone,
                                 @RequestParam(required = false) String email,
                                 @RequestParam(required = false) String address,
                                 @RequestParam(defaultValue = "ACTIVE") String status,
                                 RedirectAttributes redirectAttributes) {
        try {
            supplierService.updateSupplier(id, name, contactPerson, phone, email, address, status);
            redirectAttributes.addFlashAttribute("successMessage", "Supplier updated successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/suppliers";
    }

    @PostMapping("/{id}/delete")
    public String deleteSupplier(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            supplierService.deleteSupplier(id);
            redirectAttributes.addFlashAttribute("successMessage", "Supplier deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/suppliers";
    }
}
