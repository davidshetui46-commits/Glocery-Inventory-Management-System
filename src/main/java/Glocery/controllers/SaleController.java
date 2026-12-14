package Glocery.controllers;

import Glocery.model.Sale;
import Glocery.services.SaleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Controller
@RequestMapping("/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping
    public String sales(Model model) {
        model.addAttribute("products", saleService.getProductsForSelect());
        model.addAttribute("sales", saleService.getSales());
        model.addAttribute("totalSales", saleService.getTotalSales());
        model.addAttribute("totalRevenue", saleService.getTotalRevenue());
        model.addAttribute("totalUnitsSold", saleService.getTotalUnitsSold());
        model.addAttribute("todaySales", saleService.getTodaySales());
        model.addAttribute("todayRevenue", saleService.getTodayRevenue());
        model.addAttribute("activePage", "sales");
        return "sales";
    }

    @PostMapping
    public String createSale(@RequestParam Long productId,
                             @RequestParam Integer quantity,
                             @RequestParam(defaultValue = "CASH") String paymentMethod,
                             @RequestParam(required = false) String note,
                             RedirectAttributes redirectAttributes) {
        try {
            Sale sale = saleService.createSale(productId, quantity, paymentMethod, note);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Sale completed. Total: " + formatAmount(sale.getTotalPrice()));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sales";
    }

    private String formatAmount(BigDecimal amount) {
        return amount == null ? "0.00" : amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
