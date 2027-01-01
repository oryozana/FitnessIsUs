package com.example.fitnessisus;

import org.junit.Test;

import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RecipeCodeTest {

    @Test
    public void recipeCode_generatesEightCharAlphanumericCodeAndSanitizesTime() {
        User.setCurrentUser(new User("uid_1", "chef", "chef@example.com", 70, new Plan("2000", "140", "65"), 1, ""));
        try {
            ArrayList<Ingredient> items = new ArrayList<>();
            items.add(new Ingredient("egg", 100, 12.56, 9.51, 143));
            FirebaseMeal fbMeal = new FirebaseMeal(new Meal("Quick Eggs", items));

            RecipeCode code = new RecipeCode(fbMeal, "2027-01-01T12:00:00.123");

            assertEquals(8, code.getCode().length());
            assertTrue(code.getCode().matches("[A-Za-z0-9]{8}"));
            assertFalse(code.getExpirationTime().contains("."));
            assertEquals("2027-01-01T12:00:00*123", code.getExpirationTime());
            assertEquals(fbMeal, code.getMeal());
        } finally {
            User.setCurrentUser(null);
        }
    }
}
