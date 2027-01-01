package com.example.fitnessisus;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class IngredientTest {

    @Test
    public void scaleByGrams_calculatesMacrosCorrectly() {
        Ingredient chickenPer100g = new Ingredient("chicken breast", 100, 33.44, 4.71, 187);
        Ingredient portion = new Ingredient(chickenPer100g, 200);

        assertEquals(200.0, portion.getGrams(), 0.01);
        assertEquals(374.0, portion.getCalories(), 0.1);
        assertEquals(66.8, portion.getProteins(), 0.2);
        assertEquals(9.4, portion.getFats(), 0.2);
    }

    @Test
    public void copyConstructor_preservesValuesAndImageId() {
        Ingredient original = new Ingredient("egg", 100, 0.1256, 0.0951, 1.43, 42);
        Ingredient copy = new Ingredient(original);

        assertEquals(original.getName(), copy.getName());
        assertEquals(original.getGrams(), copy.getGrams(), 0.001);
        assertEquals(original.getCalories(), copy.getCalories(), 0.001);
        assertEquals(42, copy.getImgId());
    }

    @Test
    public void fileDescription_formatsNameAndGrams() {
        Ingredient tomato = new Ingredient("tomato", 150, 1.33, 0.3, 27);
        assertEquals("Ingredient [ tomato , 150.0 ]", tomato.generateIngredientDescriptionForFiles());
    }
}
