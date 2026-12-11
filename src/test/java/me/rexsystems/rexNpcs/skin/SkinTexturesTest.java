package me.rexsystems.rexNpcs.skin;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkinTexturesTest {

    private static final String HASH = "a3b8c1d9e2f40112233445566778899aabbccddeeff00112233445566778899a";

    @Test
    void acceptsMojangUrlsAndHashes() {
        String expected = "https://textures.minecraft.net/texture/" + HASH;
        assertEquals(expected, SkinTextures.normalizeUrl("http://textures.minecraft.net/texture/" + HASH));
        assertEquals(expected, SkinTextures.normalizeUrl(HASH.toUpperCase()));
        assertEquals(expected, SkinTextures.normalizeUrl("textures.minecraft.net/texture/" + HASH + "/"));
    }

    @Test
    void refusesOtherHosts() {
        assertNull(SkinTextures.normalizeUrl("https://example.com/skin.png"));
        assertNull(SkinTextures.normalizeUrl("https://textures.minecraft.net.evil.com/texture/" + HASH));
        assertNull(SkinTextures.normalizeUrl(null));
    }

    @Test
    void encodesSlimModel() {
        String json = new String(Base64.getDecoder().decode(SkinTextures.encode("https://textures.minecraft.net/texture/" + HASH, true)), StandardCharsets.UTF_8);
        assertTrue(json.contains("\"url\":\"https://textures.minecraft.net/texture/" + HASH + "\""));
        assertTrue(json.contains("\"model\":\"slim\""));
    }

    @Test
    void validatesNames() {
        assertTrue(SkinTextures.isValidPlayerName("Notch"));
        assertTrue(SkinTextures.isValidPlayerName("a_b_c"));
        assertFalse(SkinTextures.isValidPlayerName("this_name_is_too_long"));
        assertFalse(SkinTextures.isValidPlayerName("bad name"));
    }

    @Test
    void specDefaults() {
        assertTrue(SkinSpec.NONE.isNone());
        assertEquals("player Notch", SkinSpec.player("Notch").describe());
        assertEquals(SkinType.URL, SkinType.parse("url", SkinType.NONE));
        assertEquals(SkinType.NONE, SkinType.parse("??", SkinType.NONE));
    }
}
