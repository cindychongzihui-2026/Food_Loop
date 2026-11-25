
package model;

import java.time.LocalDateTime;

public class FoodItem {

    private final String foodId;
    private final String cafeteriaId;
    private String foodName;
    private String description;
    private String category;
    private long originalPriceCents;
    private long discountedPriceCents;
    private int initialQuantity;
    private int availableQuantity;
    private LocalDateTime preparedAt;
    private LocalDateTime collectionDeadline;
    private String allergens;
    private String dietaryInfo;
    private boolean active;

    public FoodItem(String foodId, String cafeteriaId,
                    String foodName, String description,
                    String category, long originalPriceCents,
                    long discountedPriceCents,
                    int initialQuantity, int availableQuantity,
                    LocalDateTime preparedAt,
                    LocalDateTime collectionDeadline,
                    String allergens, String dietaryInfo,
                    boolean active) {

        this.foodId = foodId;
        this.cafeteriaId = cafeteriaId;
        this.foodName = foodName;
        this.description = description;
        this.category = category;
        this.originalPriceCents = originalPriceCents;
        this.discountedPriceCents = discountedPriceCents;
        this.initialQuantity = initialQuantity;
        this.availableQuantity = availableQuantity;
        this.preparedAt = preparedAt;
        this.collectionDeadline = collectionDeadline;
        this.allergens = allergens;
        this.dietaryInfo = dietaryInfo;
        this.active = active;
    }

    public String getFoodId() {
        return foodId;
    }

    public String getCafeteriaId() {
        return cafeteriaId;
    }

    public String getFoodName() {
        return foodName;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public long getOriginalPriceCents() {
        return originalPriceCents;
    }

    public long getDiscountedPriceCents() {
        return discountedPriceCents;
    }

    public int getInitialQuantity() {
        return initialQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public LocalDateTime getPreparedAt() {
        return preparedAt;
    }

    public LocalDateTime getCollectionDeadline() {
        return collectionDeadline;
    }

    public String getAllergens() {
        return allergens;
    }

    public String getDietaryInfo() {
        return dietaryInfo;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isExpired() {
        return !LocalDateTime.now().isBefore(collectionDeadline);
    }

    public boolean isAvailable() {
        return active && !isExpired() && availableQuantity > 0;
    }

    public void reduceStock(int quantity) {
        if (quantity <= 0 || quantity > availableQuantity) {
            throw new IllegalArgumentException("Invalid stock reduction.");
        }

        availableQuantity -= quantity;
    }

    public void restoreStock(int quantity) {
        if (quantity <= 0 ||
            quantity > initialQuantity - availableQuantity) {
            throw new IllegalArgumentException("Invalid stock restoration.");
        }

        availableQuantity += quantity;
    }
}