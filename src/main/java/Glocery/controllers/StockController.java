package Glocery.controllers;

import Glocery.services.StockService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public String stock(Model model) {
        model.addAttribute("products", stockService.getProductsForSelect());
        model.addAttribute("suppliers", stockService.getSuppliersForSelect());
        model.addAttribute("batches", stockService.getBatches());
        model.addAttribute("movements", stockService.getRecentMovements());
        model.addAttribute("totalBatches", stockService.getTotalBatches());
        model.addAttribute("totalStockUnits", stockService.getTotalStockUnits());
        model.addAttribute("expiredBatches", stockService.getExpiredBatches());
        model.addAttribute("expiringSoonBatches", stockService.getExpiringSoonBatches());
        model.addAttribute("expiredCount", stockService.getExpiredCount());
        model.addAttribute("expiringSoonCount", stockService.getExpiringSoonCount());
        model.addAttribute("fefoPicks", stockService.getFefoPicks());
        model.addAttribute("expiringSoonDays", Glocery.model.StockBatch.EXPIRING_SOON_DAYS);
        model.addAttribute("activePage", "stock");
        return "stock";
    }

    @PostMapping("/receive")
    public String receiveStock(@RequestParam Long productId,
                               @RequestParam Long supplierId,
                               @RequestParam Integer quantityReceived,
                               @RequestParam String purchasePrice,
                               @RequestParam(required = false) String note,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expirationDate,
                               RedirectAttributes redirectAttributes) {
        try {
            stockService.receiveStock(productId, supplierId, quantityReceived, purchasePrice, note, expirationDate);
            redirectAttributes.addFlashAttribute("successMessage", "Stock received successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/stock";
    }
}
