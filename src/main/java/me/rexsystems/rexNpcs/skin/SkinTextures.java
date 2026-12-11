package me.rexsystems.rexNpcs.skin;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a Mojang skin URL into the base64 "textures" property the client reads.
 * The client only loads skins hosted on textures.minecraft.net, so other hosts are refused.
 */
public final class SkinTextures {

    private static final Pattern MOJANG_URL = Pattern.compile(
            "^(?:https?://)?textures\\.minecraft\\.net/texture/([0-9a-fA-F]{32,128})/?$");
    private static final Pattern HASH = Pattern.compile("^[0-9a-fA-F]{32,128}$");
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

    private SkinTextures() {
    }

    /**
     * @return the normalized https URL, or null when the input is not a textures.minecraft.net skin
     */
    public static String normalizeUrl(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim();
        if (HASH.matcher(value).matches()) {
            return "https://textures.minecraft.net/texture/" + value.toLowerCase(Locale.ROOT);
        }
        Matcher matcher = MOJANG_URL.matcher(value);
        if (!matcher.matches()) {
            return null;
        }
        return "https://textures.minecraft.net/texture/" + matcher.group(1).toLowerCase(Locale.ROOT);
    }

    public static String encode(String url, boolean slim) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\""
                + (slim ? ",\"metadata\":{\"model\":\"slim\"}" : "")
                + "}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean isValidPlayerName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static boolean isBase64(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            Base64.getDecoder().decode(value.trim());
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
