package me.rexsystems.rexNpcs.skin;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Builds the profile a mannequin wears from a {@link SkinSpec}. */
public final class SkinProfiles {

    private SkinProfiles() {
    }

    /** @return the profile, or null to keep the mannequin's default look */
    public static ResolvableProfile build(String npcId, SkinSpec skin) {
        if (skin == null || skin.isNone()) {
            return null;
        }
        return switch (skin.type()) {
            case NONE -> null;
            case PLAYER -> SkinTextures.isValidPlayerName(skin.value())
                    ? ResolvableProfile.resolvableProfile().name(skin.value()).build()
                    : null;
            case URL -> {
                String url = SkinTextures.normalizeUrl(skin.value());
                if (url == null) {
                    yield null;
                }
                yield ResolvableProfile.resolvableProfile()
                        .uuid(profileId(npcId))
                        .addProperty(new ProfileProperty("textures", SkinTextures.encode(url, skin.slim())))
                        .build();
            }
            case TEXTURE -> ResolvableProfile.resolvableProfile()
                    .uuid(profileId(npcId))
                    .addProperty(new ProfileProperty("textures", skin.value(), skin.signature()))
                    .build();
        };
    }

    /**
     * Looks a player's current skin up through the server and returns it as a fixed, signed texture,
     * so the NPC keeps that skin even if the player changes theirs later.
     */
    public static CompletableFuture<SkinSpec> lock(String playerName) {
        PlayerProfile profile = Bukkit.createProfile(playerName);
        return profile.update().thenApply(updated -> {
            for (ProfileProperty property : updated.getProperties()) {
                if ("textures".equals(property.getName())) {
                    return new SkinSpec(SkinType.TEXTURE, property.getValue(), property.getSignature(), false);
                }
            }
            return null;
        });
    }

    private static UUID profileId(String npcId) {
        return UUID.nameUUIDFromBytes(("rexnpcs:" + npcId).getBytes(StandardCharsets.UTF_8));
    }
}
