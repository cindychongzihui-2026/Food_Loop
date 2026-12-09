package service;

import model.FoodItem;
import exception.ExpiredFoodException;
import exception.InvalidFoodException;
import exception.StorageFullException;
import model.User;
import model.Cafeteria;
import util.IDGenerator;
import util.FileManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;

/** Manages surplus food listings and stock operations. */
public class FoodService {

    private static final int MAX_FOODS = 1000;
    private final Path dataFile;

    private FoodItem[] foods;

    private int foodCount;

    public FoodService() {
        this(Path.of("data", "foods.txt"));
    }

    FoodService(Path dataFile) {
        this.dataFile = dataFile;
        foods = new FoodItem[MAX_FOODS];
        foodCount = 0;

        try {
            FileManager.ensureFileExists(dataFile.toString());

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not create food data file.", e);
        }

        loadFromFile();
    }

    /** Validates and creates a surplus food listing. */
    public FoodItem addFood(User actor, FoodItem food)
            throws StorageFullException {

        if (!(actor instanceof Cafeteria)) {
            throw new InvalidFoodException(
                    "Only cafeteria users can add food.");
        }

        if (!actor.isActive()) {
            throw new InvalidFoodException(
                    "Inactive cafeteria account.");
        }

        if (food == null) {
            throw new InvalidFoodException(
                    "Food information cannot be empty.");
        }

        if (foodCount >= MAX_FOODS) {
            throw new StorageFullException(
                    "Food storage is full.");
        }

        if (!food.getCafeteriaId().equals(actor.getUserId())) {
            throw new InvalidFoodException(
                    "You cannot add food for another cafeteria.");
        }

        if (food.getInitialQuantity() != food.getAvailableQuantity()) {
            throw new InvalidFoodException(
                    "New food must start with its full quantity.");
        }

        if (!food.isActive()) {
            throw new InvalidFoodException(
                    "New food listing must be active.");
        }

        LocalDateTime now = LocalDateTime.now();

        if (food.getPreparedAt().isAfter(now)) {
            throw new InvalidFoodException(
                    "Preparation time cannot be in the future.");
        }

        if (!food.getCollectionDeadline().isAfter(now)) {
            throw new ExpiredFoodException(
                    "Collection deadline must be in the future.");
        }

        FoodItem newFood = new FoodItem(
                IDGenerator.generateId(),
                food.getCafeteriaId(),
                food.getFoodName(),
                food.getDescription(),
                food.getCategory(),
                food.getOriginalPriceCents(),
                food.getDiscountedPriceCents(),
                food.getInitialQuantity(),
                food.getInitialQuantity(),
                food.getPreparedAt(),
                food.getCollectionDeadline(),
                food.getAllergens(),
                food.getDietaryInfo(),
                true);

        foods[foodCount] = newFood;
        foodCount++;

        try {
            saveToFile();
        } catch (IllegalStateException e) {
            foodCount--;
            foods[foodCount] = null;
            throw e;
        }

        return newFood;
    }

    /** Updates an existing food listing. */
    public FoodItem updateFood(User actor, String foodId, FoodItem updatedFood) {

        if (!(actor instanceof Cafeteria)) {
            throw new InvalidFoodException(
                    "Only cafeteria users can update food.");
        }

        if (!actor.isActive()) {
            throw new InvalidFoodException(
                    "Inactive cafeteria account.");
        }

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException(
                    "Food ID cannot be empty.");
        }

        if (updatedFood == null) {
            throw new InvalidFoodException(
                    "Updated food information cannot be empty.");
        }

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodId().equals(foodId)) {

                if (!foods[i].getCafeteriaId().equals(actor.getUserId())) {
                    throw new InvalidFoodException(
                            "You cannot update another cafeteria's food.");
                }

                if (!updatedFood.getCafeteriaId().equals(actor.getUserId())) {
                    throw new InvalidFoodException(
                            "Invalid cafeteria ownership.");
                }

                // Do not allow normal updates to reactivate food.
                if (updatedFood.isActive() != foods[i].isActive()) {
                    throw new InvalidFoodException(
                            "Food active status cannot be changed through update.");
                }

                // Keep the original preparation time and collection deadline.
                FoodItem replacement = new FoodItem(
                        foods[i].getFoodId(),
                        foods[i].getCafeteriaId(),
                        updatedFood.getFoodName(),
                        updatedFood.getDescription(),
                        updatedFood.getCategory(),
                        updatedFood.getOriginalPriceCents(),
                        updatedFood.getDiscountedPriceCents(),
                        foods[i].getInitialQuantity(),
                        foods[i].getAvailableQuantity(),
                        foods[i].getPreparedAt(),
                        foods[i].getCollectionDeadline(),
                        updatedFood.getAllergens(),
                        updatedFood.getDietaryInfo(),
                        foods[i].isActive());

                FoodItem oldFood = foods[i];

                foods[i] = replacement;

                try {
                    saveToFile();
                } catch (IllegalStateException e) {
                    foods[i] = oldFood;
                    throw e;
                }

                return replacement;
            }
        }

        throw new InvalidFoodException("Food item not found.");
    }

    /** Deactivates an eligible food listing. */
    public void deactivateFood(User actor, String foodId) {

        if (!(actor instanceof Cafeteria)) {
            throw new InvalidFoodException(
                    "Only cafeteria users can deactivate food.");
        }

        if (!actor.isActive()) {
            throw new InvalidFoodException(
                    "Inactive cafeteria account.");
        }

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException(
                    "Food ID cannot be empty.");
        }

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodId().equals(foodId)) {

                if (!foods[i].getCafeteriaId().equals(actor.getUserId())) {
                    throw new InvalidFoodException(
                            "You cannot deactivate another cafeteria's food.");
                }

                if (!foods[i].isActive()) {
                    throw new InvalidFoodException(
                            "Food is already inactive.");
                }

                FoodItem oldFood = foods[i];

                FoodItem deactivatedFood = new FoodItem(
                        oldFood.getFoodId(),
                        oldFood.getCafeteriaId(),
                        oldFood.getFoodName(),
                        oldFood.getDescription(),
                        oldFood.getCategory(),
                        oldFood.getOriginalPriceCents(),
                        oldFood.getDiscountedPriceCents(),
                        oldFood.getInitialQuantity(),
                        oldFood.getAvailableQuantity(),
                        oldFood.getPreparedAt(),
                        oldFood.getCollectionDeadline(),
                        oldFood.getAllergens(),
                        oldFood.getDietaryInfo(),
                        false);

                foods[i] = deactivatedFood;

                try {
                    saveToFile();
                } catch (IllegalStateException e) {
                    foods[i] = oldFood;
                    throw e;
                }

                return;
            }
        }

        throw new InvalidFoodException("Food item not found.");
    }

    public FoodItem findById(String id) {

        if (id == null || id.trim().isEmpty()) {
            throw new InvalidFoodException(
                    "Food ID cannot be empty.");
        }

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodId().equals(id)) {
                return foods[i];
            }
        }

        throw new InvalidFoodException(
                "Food item not found.");
    }

    /** Searches, filters and sorts food listings. */
    public FoodItem[] browse(String query, String category, String sort) {

        if (query != null && (query.contains("|")
                || query.contains("\n") || query.contains("\r"))) {
            throw new InvalidFoodException(
                    "Search query contains invalid characters.");
        }

        if (category != null && (category.contains("|")
                || category.contains("\n") || category.contains("\r"))) {
            throw new InvalidFoodException(
                    "Category contains invalid characters.");
        }

        if (sort == null || sort.trim().isEmpty()) {
            sort = "deadlineAsc";
        }

        if (!sort.equalsIgnoreCase("deadlineAsc")
                && !sort.equalsIgnoreCase("priceAsc")
                && !sort.equalsIgnoreCase("priceDesc")) {
            throw new InvalidFoodException(
                    "Invalid sorting option.");
        }

        FoodItem[] results = new FoodItem[foodCount];
        int resultCount = 0;

        for (int i = 0; i < foodCount; i++) {

            FoodItem food = foods[i];

            if (!food.isActive() || !food.isAvailable() || food.isExpired()) {
                continue;
            }

            if (query != null && !query.trim().isEmpty()) {

                String keyword = query.trim()
                        .toLowerCase(java.util.Locale.ROOT);

                if (!food.getFoodName()
                        .toLowerCase(java.util.Locale.ROOT)
                        .contains(keyword)) {

                    continue;
                }
            }

            if (category != null && !category.trim().isEmpty()
                    && !food.getCategory().equalsIgnoreCase(category.trim())) {
                continue;
            }

            results[resultCount] = food;
            resultCount++;
        }

        // Sort the results.
        for (int i = 0; i < resultCount - 1; i++) {

            for (int j = 0; j < resultCount - 1 - i; j++) {

                boolean shouldSwap = false;

                if (sort.equalsIgnoreCase("priceAsc")) {

                    shouldSwap = results[j].getDiscountedPriceCents() > results[j + 1].getDiscountedPriceCents();
                }

                else if (sort.equalsIgnoreCase("priceDesc")) {

                    shouldSwap = results[j].getDiscountedPriceCents() < results[j + 1].getDiscountedPriceCents();
                }

                else if (sort.equalsIgnoreCase("deadlineAsc")) {

                    shouldSwap = results[j].getCollectionDeadline()
                            .isAfter(results[j + 1].getCollectionDeadline());
                }

                if (shouldSwap) {

                    FoodItem temp = results[j];
                    results[j] = results[j + 1];
                    results[j + 1] = temp;
                }
            }
        }

        FoodItem[] finalResults = new FoodItem[resultCount];

        for (int i = 0; i < resultCount; i++) {
            finalResults[i] = results[i];
        }

        return finalResults;
    }

    /** Retrieves listings belonging to the cafeteria. */
    public FoodItem[] listOwned(User actor) {

        if (!(actor instanceof Cafeteria)) {
            throw new InvalidFoodException(
                    "Only cafeteria users can view their food listings.");
        }

        if (!actor.isActive()) {
            throw new InvalidFoodException(
                    "Inactive cafeteria account.");
        }

        FoodItem[] results = new FoodItem[foodCount];
        int resultCount = 0;

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getCafeteriaId().equals(actor.getUserId())) {

                results[resultCount] = foods[i];
                resultCount++;
            }
        }

        FoodItem[] finalResults = new FoodItem[resultCount];

        for (int i = 0; i < resultCount; i++) {
            finalResults[i] = results[i];
        }

        return finalResults;
    }

    /** Deducts reserved quantities from available stock. */
    public void reduceStock(String foodId, int quantity) {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException(
                    "Food ID cannot be empty.");
        }

        if (quantity <= 0) {
            throw new InvalidFoodException(
                    "Quantity must be greater than zero.");
        }

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodId().equals(foodId)) {

                FoodItem food = foods[i];

                if (!food.isActive()) {
                    throw new InvalidFoodException(
                            "Food listing is inactive.");
                }

                if (food.isExpired()) {
                    throw new ExpiredFoodException(
                            "Food listing has expired.");
                }

                if (!food.isAvailable()) {
                    throw new InvalidFoodException(
                            "Food is currently unavailable.");
                }

                if (food.getAvailableQuantity() < quantity) {
                    throw new InvalidFoodException(
                            "Not enough food available.");
                }

                food.reduceStock(quantity);

                try {
                    saveToFile();
                } catch (IllegalStateException e) {
                    food.restoreStock(quantity);
                    throw e;
                }

                return;
            }
        }

        throw new InvalidFoodException(
                "Food item not found.");
    }

    /** Restores available food stock. */
    public void restoreStock(String foodId, int quantity) {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException(
                    "Food ID cannot be empty.");
        }

        if (quantity <= 0) {
            throw new InvalidFoodException(
                    "Quantity must be greater than zero.");
        }

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodId().equals(foodId)) {

                FoodItem food = foods[i];

                try {
                    food.restoreStock(quantity);
                } catch (IllegalArgumentException e) {
                    throw new InvalidFoodException(e.getMessage());
                }

                try {
                    saveToFile();
                } catch (IllegalStateException e) {

                    food.reduceStock(quantity);

                    throw e;
                }

                return;
            }
        }

        throw new InvalidFoodException(
                "Food item not found.");
    }

    private void saveToFile() {

        String[] lines = new String[foodCount];

        for (int i = 0; i < foodCount; i++) {

            FoodItem food = foods[i];

            lines[i] = food.getFoodId() + "|" +
                    food.getCafeteriaId() + "|" +
                    food.getFoodName() + "|" +
                    food.getDescription() + "|" +
                    food.getCategory() + "|" +
                    food.getOriginalPriceCents() + "|" +
                    food.getDiscountedPriceCents() + "|" +
                    food.getInitialQuantity() + "|" +
                    food.getAvailableQuantity() + "|" +
                    food.getPreparedAt() + "|" +
                    food.getCollectionDeadline() + "|" +
                    food.getAllergens() + "|" +
                    food.getDietaryInfo() + "|" +
                    food.isActive();
        }

        try {

            FileManager.writeLines(
                    dataFile.toString(),
                    lines,
                    foodCount);

        } catch (IOException | IllegalArgumentException e) {

            throw new IllegalStateException(
                    "Could not save food data.", e);
        }
    }

    private void loadFromFile() {

        try {

            FoodItem[] loadedFoods = new FoodItem[MAX_FOODS];
            int loadedCount = 0;

            int lineNumber = 0;

            String[] lines = FileManager.readLines(
                    dataFile.toString(),
                    MAX_FOODS);

            for (String line : lines) {

                lineNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] fields = line.split("\\|", -1);

                if (fields.length != 14) {
                    throw new IllegalStateException(
                            "Invalid food data at line " + lineNumber);
                }

                for (int i = 0; i < loadedCount; i++) {

                    if (loadedFoods[i].getFoodId().equals(fields[0])) {
                        throw new IllegalStateException(
                                "Duplicate food ID at line " + lineNumber);
                    }
                }

                if (!fields[13].equals("true")
                        && !fields[13].equals("false")) {

                    throw new IllegalStateException(
                            "Invalid active value at line " + lineNumber);
                }

                FoodItem food = new FoodItem(
                        fields[0],
                        fields[1],
                        fields[2],
                        fields[3],
                        fields[4],
                        Long.parseLong(fields[5]),
                        Long.parseLong(fields[6]),
                        Integer.parseInt(fields[7]),
                        Integer.parseInt(fields[8]),
                        LocalDateTime.parse(fields[9]),
                        LocalDateTime.parse(fields[10]),
                        fields[11],
                        fields[12],
                        Boolean.parseBoolean(fields[13]));

                loadedFoods[loadedCount] = food;
                loadedCount++;
            }

            foods = loadedFoods;
            foodCount = loadedCount;

        } catch (IOException | RuntimeException e) {

            throw new IllegalStateException(
                    "Could not load food data.", e);
        }
    }
}
