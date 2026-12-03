package service;

import model.FoodItem;
import model.User;
import model.Cafeteria;
import util.IDGenerator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;

public class FoodService {

    private static final int MAX_FOODS = 1000;
    private final Path dataFile = Path.of("data", "foods.txt");

    private FoodItem[] foods;

    private int foodCount;

    public FoodService() {
        foods = new FoodItem[MAX_FOODS];
        foodCount = 0;

        try {

        Files.createDirectories(dataFile.getParent());

        if (!Files.exists(dataFile)) {

            Files.createFile(dataFile);

        }

    } catch (IOException e) {

        throw new IllegalStateException(

            "Could not create food data file.", e

        );

    }

    loadFromFile();

    }

public FoodItem addFood(User actor, FoodItem food) {

    if (!(actor instanceof Cafeteria)) {
        throw new IllegalArgumentException(
            "Only cafeteria users can add food."
        );
    }

    if (!actor.isActive()) {
        throw new IllegalArgumentException(
            "Inactive cafeteria account."
        );
    }

    if (food == null) {
        throw new IllegalArgumentException(
            "Food information cannot be empty."
        );
    }

    if (foodCount >= MAX_FOODS) {
        throw new IllegalStateException(
            "Food storage is full."
        );
    }

    if (!food.getCafeteriaId().equals(actor.getUserId())) {
        throw new IllegalArgumentException(
            "You cannot add food for another cafeteria."
        );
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
        food.getAvailableQuantity(),
        food.getPreparedAt(),
        food.getCollectionDeadline(),
        food.getAllergens(),
        food.getDietaryInfo(),
        food.isActive()
    );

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

public FoodItem updateFood(User actor, String foodId, FoodItem updatedFood) {

    if (!(actor instanceof Cafeteria)) {
        throw new IllegalArgumentException(
            "Only cafeteria users can update food."
        );
    }

    if (!actor.isActive()) {
        throw new IllegalArgumentException(
            "Inactive cafeteria account."
        );
    }

    if (foodId == null || foodId.trim().isEmpty()) {
        throw new IllegalArgumentException(
            "Food ID cannot be empty."
        );
    }

    if (updatedFood == null) {
        throw new IllegalArgumentException(
            "Updated food information cannot be empty."
        );
    }

    for (int i = 0; i < foodCount; i++) {

        if (foods[i].getFoodId().equals(foodId)) {

            if (!foods[i].getCafeteriaId().equals(actor.getUserId())) {
                throw new IllegalArgumentException(
                    "You cannot update another cafeteria's food."
                );
            }

            if (!updatedFood.getCafeteriaId().equals(actor.getUserId())) {
                throw new IllegalArgumentException(
                    "Invalid cafeteria ownership."
                );
            }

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
                updatedFood.getPreparedAt(),
                updatedFood.getCollectionDeadline(),
                updatedFood.getAllergens(),
                updatedFood.getDietaryInfo(),
                updatedFood.isActive()
            );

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

    throw new IllegalArgumentException("Food item not found.");
}

public void deactivateFood(User actor, String foodId) {

    if (!(actor instanceof Cafeteria)) {
        throw new IllegalArgumentException(
            "Only cafeteria users can deactivate food."
        );
    }

    if (!actor.isActive()) {
        throw new IllegalArgumentException(
            "Inactive cafeteria account."
        );
    }

    if (foodId == null || foodId.trim().isEmpty()) {
        throw new IllegalArgumentException(
            "Food ID cannot be empty."
        );
    }

    for (int i = 0; i < foodCount; i++) {

        if (foods[i].getFoodId().equals(foodId)) {

            if (!foods[i].getCafeteriaId().equals(actor.getUserId())) {
                throw new IllegalArgumentException(
                    "You cannot deactivate another cafeteria's food."
                );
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
                false
            );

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

    throw new IllegalArgumentException("Food item not found.");
}

public FoodItem findById(String id) {

    if (id == null || id.trim().isEmpty()) {
        throw new IllegalArgumentException(
            "Food ID cannot be empty."
        );
    }

    for (int i = 0; i < foodCount; i++) {

        if (foods[i].getFoodId().equals(id)) {
            return foods[i];
        }
    }

    throw new IllegalArgumentException(
        "Food item not found."
    );
}

public FoodItem[] browse(String query, String category, String sort) {

    if (query != null && query.contains("|")) {
        throw new IllegalArgumentException(
            "Search query contains invalid characters."
        );
    }

    if (category != null && category.contains("|")) {
        throw new IllegalArgumentException(
            "Category contains invalid characters."
        );
    }

    if (sort == null || sort.trim().isEmpty()) {
        sort = "default";
    }

    if (!sort.equalsIgnoreCase("default")
            && !sort.equalsIgnoreCase("price_asc")
            && !sort.equalsIgnoreCase("price_desc")) {
        throw new IllegalArgumentException(
            "Invalid sorting option."
        );
    }

    FoodItem[] results = new FoodItem[foodCount];
    int resultCount = 0;

    for (int i = 0; i < foodCount; i++) {

        FoodItem food = foods[i];

        if (!food.isActive()) {
            continue;
        }

        if (!food.isAvailable()) {
            continue;
        }

        if (food.isExpired()) {
            continue;
        }

        if (query != null && !query.trim().isEmpty()
                && !food.getFoodName().toLowerCase()
                .contains(query.trim().toLowerCase())) {
            continue;
        }

        if (category != null && !category.trim().isEmpty()
                && !food.getCategory().equalsIgnoreCase(category.trim())) {
            continue;
        }

        results[resultCount] = food;
        resultCount++;
    }

    for (int i = 0; i < resultCount - 1; i++) {

        for (int j = 0; j < resultCount - 1 - i; j++) {

            boolean shouldSwap = false;

            if (sort.equalsIgnoreCase("price_asc")) {
                shouldSwap = results[j].getDiscountedPriceCents()
                        > results[j + 1].getDiscountedPriceCents();
            }

            if (sort.equalsIgnoreCase("price_desc")) {
                shouldSwap = results[j].getDiscountedPriceCents()
                        < results[j + 1].getDiscountedPriceCents();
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

public FoodItem[] listOwned(User actor) {

    if (!(actor instanceof Cafeteria)) {
        throw new IllegalArgumentException(
            "Only cafeteria users can view their food listings."
        );
    }

    if (!actor.isActive()) {
        throw new IllegalArgumentException(
            "Inactive cafeteria account."
        );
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

public void reduceStock(String foodId, int quantity) {

    if (foodId == null || foodId.trim().isEmpty()) {
        throw new IllegalArgumentException(
            "Food ID cannot be empty."
        );
    }

    if (quantity <= 0) {
        throw new IllegalArgumentException(
            "Quantity must be greater than zero."
        );
    }

    for (int i = 0; i < foodCount; i++) {

        if (foods[i].getFoodId().equals(foodId)) {

            FoodItem food = foods[i];

            if (!food.isActive()) {
                throw new IllegalArgumentException(
                    "Food listing is inactive."
                );
            }

            if (food.isExpired()) {
                throw new IllegalArgumentException(
                    "Food listing has expired."
                );
            }

            if (food.getAvailableQuantity() < quantity) {
                throw new IllegalArgumentException(
                    "Not enough food available."
                );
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

    throw new IllegalArgumentException(
        "Food item not found."
    );
}

public void restoreStock(String foodId, int quantity) {

    if (foodId == null || foodId.trim().isEmpty()) {
        throw new IllegalArgumentException(
            "Food ID cannot be empty."
        );
    }

    if (quantity <= 0) {
        throw new IllegalArgumentException(
            "Quantity must be greater than zero."
        );
    }

    for (int i = 0; i < foodCount; i++) {

        if (foods[i].getFoodId().equals(foodId)) {

            FoodItem food = foods[i];

            food.restoreStock(quantity);

            try {

    saveToFile();

} catch (IllegalStateException e) {

    food.reduceStock(quantity);

    throw e;

}
            return;
        }
    }

    throw new IllegalArgumentException(
        "Food item not found."
    );
}

private void saveToFile() {

    StringBuilder data = new StringBuilder();

    for (int i = 0; i < foodCount; i++) {

        FoodItem food = foods[i];

        data.append(food.getFoodId()).append("|")
            .append(food.getCafeteriaId()).append("|")
            .append(food.getFoodName()).append("|")
            .append(food.getDescription()).append("|")
            .append(food.getCategory()).append("|")
            .append(food.getOriginalPriceCents()).append("|")
            .append(food.getDiscountedPriceCents()).append("|")
            .append(food.getInitialQuantity()).append("|")
            .append(food.getAvailableQuantity()).append("|")
            .append(food.getPreparedAt()).append("|")
            .append(food.getCollectionDeadline()).append("|")
            .append(food.getAllergens()).append("|")
            .append(food.getDietaryInfo()).append("|")
            .append(food.isActive())
            .append(System.lineSeparator());
    }

    Path tempFile = dataFile.resolveSibling("foods.tmp");

    try {

        Files.writeString(
            tempFile,
            data.toString(),
            StandardCharsets.UTF_8
        );

        try {
            Files.move(
                tempFile,
                dataFile,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            );

        } catch (IOException e) {

            Files.move(
                tempFile,
                dataFile,
                StandardCopyOption.REPLACE_EXISTING
            );
        }

    } catch (IOException e) {

        throw new IllegalStateException(
            "Could not save food data.", e
        );
    }
}

private void loadFromFile() {

    try {

        FoodItem[] loadedFoods = new FoodItem[MAX_FOODS];
        int loadedCount = 0;

        int lineNumber = 0;

        for (String line : Files.readAllLines(
                dataFile, StandardCharsets.UTF_8)) {

            lineNumber++;

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] fields = line.split("\\|", -1);

            if (fields.length != 14) {
                throw new IllegalStateException(
                    "Invalid food data at line " + lineNumber
                );
            }

            if (loadedCount >= MAX_FOODS) {
                throw new IllegalStateException(
                    "Food storage capacity exceeded."
                );
            }

            for (int i = 0; i < loadedCount; i++) {
                if (loadedFoods[i].getFoodId().equals(fields[0])) {
                    throw new IllegalStateException(
                        "Duplicate food ID at line " + lineNumber
                    );
                }
            }

            if (!fields[13].equals("true")
                    && !fields[13].equals("false")) {
                throw new IllegalStateException(
                    "Invalid active value at line " + lineNumber
                );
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
                Boolean.parseBoolean(fields[13])
            );

            loadedFoods[loadedCount] = food;
            loadedCount++;
        }

        foods = loadedFoods;
        foodCount = loadedCount;

    } catch (IOException | RuntimeException e) {

        throw new IllegalStateException(
            "Could not load food data.", e
        );
    }
}
}
