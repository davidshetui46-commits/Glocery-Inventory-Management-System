package Glocery.config;

import Glocery.services.SettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAdvice {

    private final SettingsService settingsService;

    public GlobalModelAdvice(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @ModelAttribute
    public void addAppSettings(Model model) {
        try {
            model.addAttribute("appSettings", settingsService.getSettings());
        } catch (Exception e) {
            model.addAttribute("appSettings", SettingsService.defaults());
        }
    }
}
