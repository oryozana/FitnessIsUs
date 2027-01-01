package com.example.fitnessisus;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UserTest {

    @Test
    public void normalizeUsernameKey_trimsAndLowercases() {
        assertEquals("john doe", User.normalizeUsernameKey("  John Doe  "));
        assertEquals("", User.normalizeUsernameKey(null));
    }

    @Test
    public void userStoresUidAndProfileWithoutPassword() {
        Plan plan = new Plan("2000", "150", "65");
        User user = new User("uid_123", "Alex", "alex@example.com", 75.0, plan, 1, "");

        assertEquals("uid_123", user.getUid());
        assertEquals("Alex", user.getUsername());
        assertEquals("alex@example.com", user.getEmail());
        assertEquals(75.0, user.getStartingWeight(), 0.001);
        assertEquals(75.0, user.getWeight(), 0.001);
        assertEquals(2000.0, user.getCurrentPlan().getTargetCalories(), 0.001);
    }

    @Test
    public void planComparison_detectsMatchingAndDifferentTargets() {
        Plan a = new Plan("2000", "150", "65");
        Plan b = new Plan("2000", "150", "65");
        Plan c = new Plan("1800", "150", "65");

        assertTrue(Plan.isTheSamePlan(a, b));
        assertFalse(Plan.isTheSamePlan(a, c));
        assertFalse(Plan.isTheSamePlan(a, null));
    }
}
