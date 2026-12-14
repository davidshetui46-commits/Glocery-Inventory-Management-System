package Glocery.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "system_settings")
public class SystemSettings {

    @Id
    private Long id = 1L;

    // Business information
    private String businessName = "Grocery Inventory System";
    private String businessAddress = "";
    private String businessPhone = "";
    private String businessEmail = "";
    private String taxNumber = "";

    // Currency settings
    private String currencyCode = "TZS";
    private String currencySymbol = "TSh";
    private Integer currencyDecimals = 2;

    // System preferences
    private Integer lowStockThreshold = 10;
    private Integer expiringSoonDays = 30;
    private String dateFormat = "yyyy-MM-dd";

    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public String getBusinessAddress() { return businessAddress; }
    public void setBusinessAddress(String businessAddress) { this.businessAddress = businessAddress; }
    public String getBusinessPhone() { return businessPhone; }
    public void setBusinessPhone(String businessPhone) { this.businessPhone = businessPhone; }
    public String getBusinessEmail() { return businessEmail; }
    public void setBusinessEmail(String businessEmail) { this.businessEmail = businessEmail; }
    public String getTaxNumber() { return taxNumber; }
    public void setTaxNumber(String taxNumber) { this.taxNumber = taxNumber; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getCurrencySymbol() { return currencySymbol; }
    public void setCurrencySymbol(String currencySymbol) { this.currencySymbol = currencySymbol; }
    public Integer getCurrencyDecimals() { return currencyDecimals; }
    public void setCurrencyDecimals(Integer currencyDecimals) { this.currencyDecimals = currencyDecimals; }
    public Integer getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(Integer lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
    public Integer getExpiringSoonDays() { return expiringSoonDays; }
    public void setExpiringSoonDays(Integer expiringSoonDays) { this.expiringSoonDays = expiringSoonDays; }
    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
