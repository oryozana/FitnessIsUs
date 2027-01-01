package com.example.fitnessisus;

import org.junit.Test;

import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DailyMenuTest {

    private Meal makeSimpleMeal(String name, double grams, double proteins, double fats, double calories) {
        ArrayList<Ingredient> items = new ArrayList<>();
        items.add(new Ingredient(name, grams, proteins, fats, calories));
        return new Meal(name, items);
    }

    @Test
    public void addMeals_calculatesDailyTotalsAndFlags() {
        DailyMenu menu = new DailyMenu("01_01_2027");
        assertFalse(menu.hasBreakfast());
        assertFalse(menu.hasLunch());
        assertFalse(menu.hasDinner());

        menu.addBreakfast(makeSimpleMeal("egg", 100, 12.5, 9.5, 143));
        menu.addLunch(makeSimpleMeal("chicken", 200, 66.8, 9.4, 374));
        menu.correctNutritiousValues();

        assertTrue(menu.hasBreakfast());
        assertTrue(menu.hasLunch());
        assertFalse(menu.hasDinner());
        assertEquals(517.0, menu.getTotalCalories(), 0.01);
        assertEquals(79.3, menu.getTotalProteins(), 0.01);
        assertEquals(18.9, menu.getTotalFats(), 0.01);
    }

    @Test
    public void replaceMeal_updatesInPlaceWithoutDuplicating() {
        DailyMenu menu = new DailyMenu("01_01_2027");
        Meal original = makeSimpleMeal("chicken", 200, 66.8, 9.4, 374);
        Meal edited = makeSimpleMeal("chicken", 250, 83.5, 11.75, 467.5);

        menu.addLunch(original);
        menu.replaceMeal(original, edited, "Lunch");
        menu.correctNutritiousValues();

        assertEquals(1, menu.getLunch().size());
        assertEquals(467.5, menu.getTotalCalories(), 0.01);
        assertEquals(83.5, menu.getTotalProteins(), 0.01);
    }

    @Test
    public void removeMeal_reducesTotalsAndClearsSection() {
        DailyMenu menu = new DailyMenu("01_01_2027");
        Meal dinner = makeSimpleMeal("pasta", 150, 16.5, 0.2, 529.5);

        menu.addDinner(dinner);
        assertTrue(menu.hasDinner());

        menu.removeMeal(dinner, "Dinner");
        menu.correctNutritiousValues();

        assertFalse(menu.hasDinner());
        assertEquals(0.0, menu.getTotalCalories(), 0.01);
    }
}
