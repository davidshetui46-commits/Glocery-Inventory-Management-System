package Glocery.controllers;

import Glocery.model.Product;
import Glocery.model.User;
import Glocery.repository.SaleRepository;
import Glocery.services.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
public class DashboardController {

    private final UserService userService;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final SupplierService supplierService;
    private final SaleService saleService;
    private final InventoryReportService inventoryReportService;

    public DashboardController(UserService userService,
                               ProductService productService,
                               CategoryService categoryService,
                               SupplierService supplierService,
                               SaleService saleService,
                               InventoryReportService inventoryReportService) {
        this.userService = userService;
        this.productService = productService;
        this.categoryService = categoryService;
        this.supplierService = supplierService;
        this.saleService = saleService;
        this.inventoryReportService = inventoryReportService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User user = userService.getUserByUsername(authentication.getName());

        long totalUsers = userService.getTotalUsers();
        long activeUsers = userService.getActiveUsers();
        long inactiveUsers = userService.getInactiveUsers();
        long adminUsers = userService.getAdminUsers();
        long activePercent = totalUsers == 0 ? 0 : Math.round((activeUsers * 100.0) / totalUsers);
        long inactivePercent = totalUsers == 0 ? 0 : Math.round((inactiveUsers * 100.0) / totalUsers);
        long adminPercent = totalUsers == 0 ? 0 : Math.round((adminUsers * 100.0) / totalUsers);

        model.addAttribute("currentUser", user);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("activeUsers", activeUsers);
        model.addAttribute("inactiveUsers", inactiveUsers);
        model.addAttribute("adminUsers", adminUsers);
        model.addAttribute("activePercent", activePercent);
        model.addAttribute("inactivePercent", inactivePercent);
        model.addAttribute("adminPercent", adminPercent);

        model.addAttribute("totalProducts", productService.getTotalProducts());
        model.addAttribute("activeProducts", productService.getActiveProducts());
        model.addAttribute("totalCategories", categoryService.getTotalCategories());
        model.addAttribute("totalSuppliers", supplierService.getTotalSuppliers());
        model.addAttribute("totalUnits", inventoryReportService.getTotalUnits());
        model.addAttribute("stockCostValue", inventoryReportService.getStockCostValue());
        model.addAttribute("stockSellingValue", inventoryReportService.getStockSellingValue());
        model.addAttribute("lowStockCount", inventoryReportService.getLowStockCount());
        model.addAttribute("expiringSoonCount", inventoryReportService.getNearExpiryCount());
        model.addAttribute("expiredCount", inventoryReportService.getExpiredCount());

        model.addAttribute("todaySales", saleService.getTodaySales());
        model.addAttribute("todayRevenue", saleService.getTodayRevenue());
        model.addAttribute("totalSalesCount", saleService.getTotalSales());
        model.addAttribute("totalRevenue", saleService.getTotalRevenue());
        model.addAttribute("totalUnitsSold", saleService.getTotalUnitsSold());

        List<SaleRepository.PeriodSales> daily = new ArrayList<>(saleService.getDailyReport());
        daily.sort(Comparator.comparing(SaleRepository.PeriodSales::getPeriod));
        if (daily.size() > 7) {
            daily = daily.subList(daily.size() - 7, daily.size());
        }
        List<String> trendLabels = new ArrayList<>();
        List<Double> trendRevenue = new ArrayList<>();
        List<Long> trendOrders = new ArrayList<>();
        for (SaleRepository.PeriodSales period : daily) {
            trendLabels.add(period.getPeriod());
            trendRevenue.add(period.getRevenue() == null ? 0.0 : period.getRevenue().doubleValue());
            trendOrders.add(period.getOrders());
        }
        model.addAttribute("trendLabels", trendLabels);
        model.addAttribute("trendRevenue", trendRevenue);
        model.addAttribute("trendOrders", trendOrders);

        List<Product> byStock = new ArrayList<>(inventoryReportService.getAvailableStock());
        byStock.sort(Comparator.comparingInt(p -> p.getStockQuantity() == null ? 0 : p.getStockQuantity()));
        java.util.Collections.reverse(byStock);
        if (byStock.size() > 8) {
            byStock = byStock.subList(0, 8);
        }
        List<String> stockLabels = new ArrayList<>();
        List<Integer> stockValues = new ArrayList<>();
        for (Product product : byStock) {
            stockLabels.add(product.getName());
            stockValues.add(product.getStockQuantity() == null ? 0 : product.getStockQuantity());
        }
        model.addAttribute("stockLabels", stockLabels);
        model.addAttribute("stockValues", stockValues);

        List<Glocery.model.Sale> sales = saleService.getSales();
        model.addAttribute("recentSales", sales.size() > 6 ? sales.subList(0, 6) : sales);

        model.addAttribute("pageTitle", "Dashboard");
        model.addAttribute("activePage", "dashboard");
        return "dashboard";
    }
}
