package me.rexsystems.rexNpcs.npc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LookMathTest {

    @Test
    void yawFollowsMinecraftCompass() {
        assertEquals(0F, LookMath.yaw(0, 1), 0.01F);      // south
        assertEquals(90F, LookMath.yaw(-1, 0), 0.01F);    // west
        assertEquals(-90F, LookMath.yaw(1, 0), 0.01F);    // east
        assertEquals(180F, Math.abs(LookMath.yaw(0, -1)), 0.01F); // north
    }

    @Test
    void pitchIsNegativeWhenLookingUp() {
        assertEquals(-45F, LookMath.pitch(1, 1, 0), 0.01F);
        assertEquals(45F, LookMath.pitch(0, -1, 1), 0.01F);
        assertEquals(-90F, LookMath.pitch(0, 3, 0), 0.01F);
    }

    @Test
    void wrapsAngles() {
        assertEquals(-170F, LookMath.wrap(190F), 0.01F);
        assertEquals(170F, LookMath.wrap(-190F), 0.01F);
    }

    @Test
    void validatesIds() {
        assertTrue(NpcIds.isValid("shop_keeper-1"));
        assertFalse(NpcIds.isValid("Shop"));
        assertFalse(NpcIds.isValid(""));
        assertEquals("shop", NpcIds.normalize(" Shop "));
    }
}
