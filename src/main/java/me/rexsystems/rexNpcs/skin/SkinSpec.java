package me.rexsystems.rexNpcs.skin;

/**
 * Where an NPC's skin comes from.
 * <ul>
 *     <li>PLAYER: a Minecraft account name. The client looks the skin up, so it follows skin changes.</li>
 *     <li>URL: a textures.minecraft.net skin URL (or just its hash).</li>
 *     <li>TEXTURE: a raw "textures" value, with an optional Mojang signature.</li>
 * </ul>
 */
public record SkinSpec(SkinType type, String value, String signature, boolean slim) {

    public static final SkinSpec NONE = new SkinSpec(SkinType.NONE, "", null, false);

    public SkinSpec {
        type = type == null ? SkinType.NONE : type;
        value = value == null ? "" : value.trim();
        signature = signature == null || signature.isBlank() ? null : signature.trim();
    }

    public static SkinSpec player(String name) {
        return new SkinSpec(SkinType.PLAYER, name, null, false);
    }

    public boolean isNone() {
        return type == SkinType.NONE || value.isEmpty();
    }

    public SkinSpec withSlim(boolean slim) {
        return new SkinSpec(type, value, signature, slim);
    }

    public String describe() {
        return switch (type) {
            case NONE -> "default";
            case PLAYER -> "player " + value;
            case URL -> "url " + value + (slim ? " (slim)" : "");
            case TEXTURE -> "texture" + (signature != null ? " (signed)" : "") + (slim ? " (slim)" : "");
        };
    }
}
