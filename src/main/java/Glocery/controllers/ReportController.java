package Glocery.controllers;

import Glocery.services.SaleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final SaleService saleService;

    public ReportController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping
    public String reports(Model model) {
        model.addAttribute("daily", saleService.getDailyReport());
        model.addAttribute("weekly", saleService.getWeeklyReport());
        model.addAttribute("monthly", saleService.getMonthlyReport());
        model.addAttribute("bestSelling", saleService.getBestSellingProducts());
        model.addAttribute("sales", saleService.getSales());
        model.addAttribute("totalSales", saleService.getTotalSales());
        model.addAttribute("totalRevenue", saleService.getTotalRevenue());
        model.addAttribute("totalUnitsSold", saleService.getTotalUnitsSold());
        model.addAttribute("activePage", "reports");
        return "reports";
    }
}
