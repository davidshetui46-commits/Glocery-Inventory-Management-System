package Glocery.controllers;

import Glocery.services.InventoryReportService;
import Glocery.services.SettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/inventory-reports")
public class InventoryReportController {

    private final InventoryReportService inventoryReportService;
    private final SettingsService settingsService;

    public InventoryReportController(InventoryReportService inventoryReportService, SettingsService settingsService) {
        this.inventoryReportService = inventoryReportService;
        this.settingsService = settingsService;
    }

    @GetMapping
    public String reports(Model model) {
        model.addAttribute("availableStock", inventoryReportService.getAvailableStock());
        model.addAttribute("lowStock", inventoryReportService.getLowStockProducts());
        model.addAttribute("expiredBatches", inventoryReportService.getExpiredBatches());
        model.addAttribute("nearExpiryBatches", inventoryReportService.getNearExpiryBatches());
        model.addAttribute("movements", inventoryReportService.getStockMovements());

        model.addAttribute("totalProducts", inventoryReportService.getTotalProducts());
        model.addAttribute("totalUnits", inventoryReportService.getTotalUnits());
        model.addAttribute("stockCostValue", inventoryReportService.getStockCostValue());
        model.addAttribute("stockSellingValue", inventoryReportService.getStockSellingValue());
        model.addAttribute("lowStockCount", inventoryReportService.getLowStockCount());
        model.addAttribute("expiredCount", inventoryReportService.getExpiredCount());
        model.addAttribute("nearExpiryCount", inventoryReportService.getNearExpiryCount());
        model.addAttribute("receiveCount", inventoryReportService.getReceiveCount());
        model.addAttribute("saleCount", inventoryReportService.getSaleCount());
        model.addAttribute("lowStockThreshold", settingsService.getSettings().getLowStockThreshold());
        model.addAttribute("expiringSoonDays", settingsService.getSettings().getExpiringSoonDays());
        model.addAttribute("activePage", "inventoryReports");
        return "inventory-reports";
    }
}
