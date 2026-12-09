package service;

import model.WasteRecord;

import java.util.Locale;

/** Processes waste history, filtering and summary statistics. */
public class WasteHistoryService {

    /** Generates filtered waste history and summary statistics. */
    public Overview generate(
            WasteRecord[] records,
            String query,
            String category) {

        String search = query == null
                ? ""
                : query.trim().toLowerCase(Locale.ROOT);

        String selectedCategory = category == null
                ? "ALL"
                : category;

        long totalPortions = 0;
        double totalWasteKg = 0;

        String[] categories = new String[records.length];
        int categoryCount = 0;

        WasteRecord[] filtered = new WasteRecord[records.length];
        int filteredCount = 0;

        for (WasteRecord record : records) {

            // Calculate overall statistics

            totalPortions += record.getLeftoverQuantity();
            totalWasteKg += record.getWasteKg();

            // Collect unique food categories

            boolean exists = false;

            for (int i = 0; i < categoryCount; i++) {

                if (categories[i].equals(
                        record.getFoodCategory())) {

                    exists = true;
                    break;
                }
            }

            if (!exists) {

                categories[categoryCount] = record.getFoodCategory();

                categoryCount++;
            }

            // Category filter

            boolean matchesCategory = "ALL".equals(selectedCategory)
                    || record.getFoodCategory()
                            .equals(selectedCategory);

            // Search by category, reason or date

            boolean matchesSearch = record.getFoodCategory()
                    .toLowerCase(Locale.ROOT)
                    .contains(search)

                    || record.getReason()
                            .toLowerCase(Locale.ROOT)
                            .contains(search)

                    || record.getDate()
                            .toString()
                            .contains(search);

            if (matchesCategory && matchesSearch) {

                filtered[filteredCount] = record;

                filteredCount++;
            }
        }

        // Sort categories alphabetically

        for (int i = 1; i < categoryCount; i++) {

            String current = categories[i];

            int j = i - 1;

            while (j >= 0
                    && categories[j].compareTo(current) > 0) {

                categories[j + 1] = categories[j];

                j--;
            }

            categories[j + 1] = current;
        }

        // Sort waste records by date: newest first

        for (int i = 1; i < filteredCount; i++) {

            WasteRecord current = filtered[i];

            int j = i - 1;

            while (j >= 0
                    && filtered[j].getDate()
                            .isBefore(current.getDate())) {

                filtered[j + 1] = filtered[j];

                j--;
            }

            filtered[j + 1] = current;
        }

        // Create exact-sized arrays

        String[] finalCategories = new String[categoryCount];

        for (int i = 0; i < categoryCount; i++) {

            finalCategories[i] = categories[i];
        }

        WasteRecord[] finalRecords = new WasteRecord[filteredCount];

        for (int i = 0; i < filteredCount; i++) {

            finalRecords[i] = filtered[i];
        }

        return new Overview(
                records.length,
                totalPortions,
                totalWasteKg,
                finalCategories,
                filteredCount,
                finalRecords);
    }

    public record Overview(
            int totalRecords,
            long totalPortions,
            double totalWasteKg,
            String[] categories,
            int filteredCount,
            WasteRecord[] records) {
    }
}
