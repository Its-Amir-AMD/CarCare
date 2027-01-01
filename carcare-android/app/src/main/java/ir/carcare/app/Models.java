package ir.carcare.app;

import java.util.ArrayList;
import java.util.List;

/** Plain data objects used by the SQLite layer and UI. */
public final class Models {

    private Models() {}

    public static class Car {
        public long id;
        public String name = "";
        public String brand = "";
        public String model = "";
        public String trim = "";
        public int year;
        public String plate = "";
        public double odometerKm;
        public int engineCc;
        public String fuelType = "";
        public String imageFile = "";
        public long createdAt;
    }

    public static class OilChange {
        public long id;
        public long carId;
        public int dateJalali;
        public double odometerKm;
        public String oilBrand = "";
        public String oilName = "";
        public String viscosity = "";
        public String standard = "";
        public double oilLiters;
        public boolean filterChanged = true;
        public String filterBrand = "";
        public double oilCost;
        public double filterCost;
        public double laborCost;
        public String workshop = "";
        public String notes = "";
        public String invoiceImage = "";
        public double intervalKm;
        public int intervalMonths;
        public int nextDateJalali;
        public double nextOdometerKm;
        public boolean remindEnabled = true;
        public int remindBeforeDays = 14;
        public int remindBeforeKm = 500;
        public long createdAt;

        public double totalCost() { return oilCost + filterCost + laborCost; }
    }

    public static class ServiceRecord {
        public long id;
        public long carId;
        public String type = ServiceTypes.OTHER;
        public String customType = "";
        public int dateJalali;
        public double odometerKm;
        public double cost;
        public String notes = "";
        public double intervalKm;
        public int intervalMonths;
        public int nextDateJalali;
        public double nextOdometerKm;
        public boolean remindEnabled = true;
        public int remindBeforeDays = 14;
        public int remindBeforeKm = 500;
        public long createdAt;

        public String title() {
            if (ServiceTypes.OTHER.equals(type)) {
                return customType == null || customType.trim().isEmpty() ? "سایر سرویس‌ها" : customType.trim();
            }
            return ServiceTypes.label(type);
        }
    }

    public static class Reminder {
        public long id;
        public long carId; // 0 = all cars / general
        public String type = ReminderTypes.OTHER;
        public String title = "";
        public int dueDateJalali;
        public double dueOdometerKm; // 0 = no odometer limit
        public String notes = "";
        public boolean enabled = true;
        public int remindBeforeDays = 14;
        public int remindBeforeKm = 500;
        public long createdAt;
    }

    public static class HistoryItem {
        public String source; // "oil" or "service"
        public long id;
        public long carId;
        public String typeKey;
        public String title;
        public int dateJalali;
        public double odometerKm;
        public double cost;
        public String notes = "";
        public boolean remindEnabled;
    }

    public static class Expense {
        public double oilAndFilter;
        public double labor;
        public double otherServices;
        public double total() { return oilAndFilter + labor + otherServices; }
    }

    public static class MonthTotal {
        public int year;
        public int month;
        public String label;
        public double total;
        public MonthTotal(int year, int month, String label) {
            this.year = year;
            this.month = month;
            this.label = label;
        }
    }

    public static class CarExpense {
        public long carId;
        public String carName;
        public double total;
        public double thisMonth;
        public int records;
        public List<HistoryItem> items = new ArrayList<>();
    }
}
