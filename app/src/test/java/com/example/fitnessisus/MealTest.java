package com.example.fitnessisus;

import org.junit.Test;

import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

public class MealTest {

    @Test
    public void mealTotals_sumAllIngredients() {
        ArrayList<Ingredient> list = new ArrayList<>();
        list.add(new Ingredient("Chicken Breast", 200, 66.88, 9.42, 374));
        list.add(new Ingredient("Rice", 150, 13.05, 1.05, 526.5));

        Meal meal = new Meal("Lunch Bowl", list);

        assertEquals(350.0, meal.getGrams(), 0.01);
        assertEquals(900.5, meal.getCalories(), 0.01);
        assertEquals(79.93, meal.getProteins(), 0.01);
        assertEquals(10.47, meal.getFats(), 0.01);
    }

    @Test
    public void removeIngredient_updatesMealTotals() {
        Ingredient chicken = new Ingredient("chicken breast", 200, 66.88, 9.42, 374);
        Ingredient rice = new Ingredient("rice", 100, 8.7, 0.7, 351);

        ArrayList<Ingredient> list = new ArrayList<>();
        list.add(chicken);
        list.add(rice);

        Meal meal = new Meal("Dinner", list);
        meal.removeNeededIngredientForMeal(rice);

        assertEquals(1, meal.getNeededIngredientsForMeal().size());
        assertEquals(200.0, meal.getGrams(), 0.01);
        assertEquals(374.0, meal.getCalories(), 0.01);
    }

    @Test
    public void deepCopyIngredients_returnsIndependentList() {
        ArrayList<Ingredient> list = new ArrayList<>();
        list.add(new Ingredient("egg", 100, 12.56, 9.51, 143));

        Meal meal = new Meal("Eggs", list);
        ArrayList<Ingredient> copy = meal.getNeededIngredientsForMeal2();

        assertEquals(1, copy.size());
        assertNotSame(meal.getNeededIngredientsForMeal().get(0), copy.get(0));
    }

    @Test
    public void fileDescription_containsMealNameAndIngredients() {
        ArrayList<Ingredient> list = new ArrayList<>();
        list.add(new Ingredient("egg", 100, 12.56, 9.51, 143));

        Meal meal = new Meal("Omelette", list);
        assertEquals("Meal [ Omelette:    Ingredient [ egg , 100.0 ] ]", meal.generateMealDescriptionForFiles());
    }
}
