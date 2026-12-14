package Glocery.services;

import Glocery.model.SystemSettings;
import Glocery.repository.SystemSettingsRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SettingsService {

    private static final Long SETTINGS_ID = 1L;

    private final SystemSettingsRepository settingsRepository;

    public SettingsService(SystemSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public static SystemSettings defaults() {
        return new SystemSettings();
    }

    public synchronized SystemSettings getSettings() {
        return settingsRepository.findById(SETTINGS_ID).orElseGet(() -> {
            SystemSettings settings = defaults();
            settings.setId(SETTINGS_ID);
            settings.setUpdatedAt(LocalDateTime.now());
            return settingsRepository.save(settings);
        });
    }

    public SystemSettings updateBusiness(String businessName, String businessAddress, String businessPhone,
                                         String businessEmail, String taxNumber) {
        SystemSettings settings = getSettings();
        settings.setBusinessName(require(businessName, "Business name", 120));
        settings.setBusinessAddress(trimTo(businessAddress, 255));
        settings.setBusinessPhone(trimTo(businessPhone, 40));
        String email = trimTo(businessEmail, 120);
        if (!email.isEmpty() && !isValidEmail(email)) {
            throw new IllegalArgumentException("Enter a valid business email");
        }
        settings.setBusinessEmail(email);
        settings.setTaxNumber(trimTo(taxNumber, 60));
        return save(settings);
    }

    public SystemSettings updateCurrency(String currencyCode, String currencySymbol, Integer currencyDecimals) {
        SystemSettings settings = getSettings();
        String code = require(currencyCode, "Currency code", 10).toUpperCase();
        if (!code.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency code must be 3 letters (e.g. TZS, USD)");
        }
        String symbol = require(currencySymbol, "Currency symbol", 5);
        int decimals = range(currencyDecimals, "Decimal places", 0, 4);
        settings.setCurrencyCode(code);
        settings.setCurrencySymbol(symbol);
        settings.setCurrencyDecimals(decimals);
        return save(settings);
    }

    public SystemSettings updatePreferences(Integer lowStockThreshold, Integer expiringSoonDays, String dateFormat) {
        SystemSettings settings = getSettings();
        settings.setLowStockThreshold(range(lowStockThreshold, "Low-stock threshold", 0, 100000));
        settings.setExpiringSoonDays(range(expiringSoonDays, "Expiring-soon days", 1, 365));
        String format = require(dateFormat, "Date format", 40);
        settings.setDateFormat(format);
        return save(settings);
    }

    private SystemSettings save(SystemSettings settings) {
        settings.setUpdatedAt(LocalDateTime.now());
        return settingsRepository.save(settings);
    }

    private String require(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(field + " must be at most " + max + " characters");
        }
        return trimmed;
    }

    private String trimTo(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    private int range(Integer value, String field, int min, int max) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(field + " must be between " + min + " and " + max);
        }
        return value;
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }
}
