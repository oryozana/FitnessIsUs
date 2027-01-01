package com.example.fitnessisus;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PlanTest {

    @Test
    public void cuttingPlan_keepsFullProteinTarget() {
        Plan cut = new Plan("Lose weight", "Male", 80, 180, 28, "Moderately active");
        Plan maintain = new Plan("Maintain weight", "Male", 80, 180, 28, "Moderately active");

        assertTrue(cut.getTargetCalories() < maintain.getTargetCalories());
        assertTrue(cut.getTargetProteins() >= maintain.getTargetProteins());
        assertEquals(144.0, cut.getTargetProteins(), 1.0);
    }

    @Test
    public void femaleBulkingPlan_keepsHealthyFatFloor() {
        Plan bulk = new Plan("Gain weight", "Female", 58, 165, 24, "Moderately active");

        assertTrue(bulk.getTargetCalories() > 1700);
        assertTrue(bulk.getTargetFats() >= 58 * 0.85 - 1);
    }
}
