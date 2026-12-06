package service;

import model.FoodItem;
import model.Cafeteria;
import java.time.LocalDateTime;
import exception.InvalidFoodException;
import java.nio.file.Path;

public class FoodServiceTest {
    public static void main(String[] args) throws Exception {

        FoodService service = new FoodService(
                Path.of("data", "foods-test.txt"));

        FoodItem[] savedFoods = service.listOwned(
                new Cafeteria(
                        "CAF001",
                        "Test Cafeteria",
                        "test@email.com",
                        "password",
                        true,
                        "Test Cafeteria",
                        "Block A"));

        System.out.println("Saved food count: " + savedFoods.length);

        for (FoodItem food : savedFoods) {
            System.out.println("Loaded food: " + food.getFoodName());
            System.out.println("Available quantity: " + food.getAvailableQuantity());
            System.out.println("Active: " + food.isActive());
        }

        // Create a cafeteria account
        Cafeteria cafeteria = new Cafeteria(
                "CAF001",
                "Test Cafeteria",
                "test@email.com",
                "passwordHash",
                true,
                "Test Food Stall",
                "Campus");

        LocalDateTime preparedAt = LocalDateTime.now().minusHours(1);
        LocalDateTime deadline = LocalDateTime.now().plusHours(3);

        // Create a food item
        FoodItem food = new FoodItem(
                "TEMP001",
                "CAF001",
                "Chicken Rice",
                "Delicious chicken rice",
                "Rice",
                1000,
                700,
                10,
                10,
                preparedAt,
                deadline,
                "None",
                "Halal",
                true);

        // Test 1: Add food
        FoodItem addedFood = service.addFood(cafeteria, food);

        System.out.println("Test 1: Add Food");
        System.out.println("Food added: " + addedFood.getFoodName());
        System.out.println("Food ID: " + addedFood.getFoodId());
        System.out.println();

        // Test 2: Find food
        FoodItem foundFood = service.findById(
                addedFood.getFoodId());

        System.out.println("Test 2: Find Food");
        System.out.println("Found: " + foundFood.getFoodName());
        System.out.println();

        // Test 3: Browse food
        FoodItem[] results = service.browse(
                "Chicken",
                "Rice",
                "deadlineAsc");

        System.out.println("Test 3: Browse Food");
        System.out.println("Number of results: " + results.length);
        System.out.println();

        // Test 4: List cafeteria's food
        FoodItem[] owned = service.listOwned(cafeteria);

        System.out.println("Test 4: List Owned Food");
        System.out.println("Number of food items: " + owned.length);
        System.out.println();

        // Test 5: Reduce stock
        service.reduceStock(addedFood.getFoodId(), 3);

        System.out.println("Test 5: Reduce Stock");
        System.out.println(
                "Available quantity: " +
                        addedFood.getAvailableQuantity());
        System.out.println();

        // Test 6: Restore stock
        service.restoreStock(addedFood.getFoodId(), 2);

        System.out.println("Test 6: Restore Stock");
        System.out.println(
                "Available quantity: " +
                        addedFood.getAvailableQuantity());
        System.out.println();

        // Test 7: Update food
        FoodItem updatedFood = new FoodItem(
                "TEMP002",
                "CAF001",
                "Fried Rice",
                "Special fried rice",
                "Rice",
                1200,
                900,
                10,
                10,
                preparedAt,
                deadline,
                "Egg",
                "Halal",
                true);

        FoodItem replacement = service.updateFood(
                cafeteria,
                addedFood.getFoodId(),
                updatedFood);

        System.out.println("Test 7: Update Food");
        System.out.println("Updated name: " + replacement.getFoodName());
        System.out.println();

        // Test 8: Deactivate food
        service.deactivateFood(
                cafeteria,
                addedFood.getFoodId());

        System.out.println("Test 8: Deactivate Food");
        System.out.println(
                "Food active: " +
                        service.findById(addedFood.getFoodId()).isActive());
        System.out.println();

        System.out.println("Test 9: Invalid Food Price");

        try {
            FoodItem invalidFood = new FoodItem(
                    "TEMP003",
                    "CAF001",
                    "Burger",
                    "Cheese burger",
                    "Fast Food",
                    -100,
                    500,
                    10,
                    10,
                    preparedAt,
                    deadline,
                    "Milk",
                    "None",
                    true);

            System.out.println("FAIL: Invalid price accepted.");

        } catch (IllegalArgumentException e) {
            System.out.println("PASS: Negative price rejected.");
        }

        System.out.println();

        System.out.println("Test 10: Empty Food ID");

        try {
            service.findById(" ");

            System.out.println("FAIL: Empty ID accepted.");

        } catch (InvalidFoodException e) {
            System.out.println("PASS: Empty ID rejected.");
        }

        System.out.println();

        System.out.println("Test 11: Invalid Stock Quantity");

        try {
            service.reduceStock(
                    addedFood.getFoodId(),
                    0);

            System.out.println("FAIL: Invalid quantity accepted.");

        } catch (InvalidFoodException e) {
            System.out.println("PASS: Invalid quantity rejected.");
        }

        System.out.println();

        System.out.println("All tests completed!");
    }
}
