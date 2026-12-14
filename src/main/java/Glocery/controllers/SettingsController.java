package Glocery.controllers;

import Glocery.services.SettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public String settings(Model model) {
        model.addAttribute("settings", settingsService.getSettings());
        model.addAttribute("activePage", "settings");
        return "settings";
    }

    @PostMapping("/business")
    public String updateBusiness(@RequestParam String businessName,
                                 @RequestParam(required = false) String businessAddress,
                                 @RequestParam(required = false) String businessPhone,
                                 @RequestParam(required = false) String businessEmail,
                                 @RequestParam(required = false) String taxNumber,
                                 RedirectAttributes redirectAttributes) {
        try {
            settingsService.updateBusiness(businessName, businessAddress, businessPhone, businessEmail, taxNumber);
            redirectAttributes.addFlashAttribute("successMessage", "Business information saved.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/settings";
    }

    @PostMapping("/currency")
    public String updateCurrency(@RequestParam String currencyCode,
                                 @RequestParam String currencySymbol,
                                 @RequestParam Integer currencyDecimals,
                                 RedirectAttributes redirectAttributes) {
        try {
            settingsService.updateCurrency(currencyCode, currencySymbol, currencyDecimals);
            redirectAttributes.addFlashAttribute("successMessage", "Currency settings saved.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/settings";
    }

    @PostMapping("/preferences")
    public String updatePreferences(@RequestParam Integer lowStockThreshold,
                                    @RequestParam Integer expiringSoonDays,
                                    @RequestParam String dateFormat,
                                    RedirectAttributes redirectAttributes) {
        try {
            settingsService.updatePreferences(lowStockThreshold, expiringSoonDays, dateFormat);
            redirectAttributes.addFlashAttribute("successMessage", "System preferences saved.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/settings";
    }
}
