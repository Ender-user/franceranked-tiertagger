package fr.tear.francerankedtiertagger.api;

import com.google.gson.JsonObject;

/**
 * Représente une entrée de tier pour un joueur sur un mode donné.
 * Reflète la structure utilisée par FranceRanked dans plusieurs endpoints publics
 * (ex: /api/v1/leaderboard -> tiers[]).
 */
public class PlayerTier {

    public final int tier;          // 1 (meilleur) à 5 (moins bon)
    public final boolean high;      // true = position "high" (HT), false = "low" (LT)
    public final boolean retired;
    public final String modeSlug;
    public final String modeName;

    public PlayerTier(int tier, boolean high, boolean retired, String modeSlug, String modeName) {
        this.tier = tier;
        this.high = high;
        this.retired = retired;
        this.modeSlug = modeSlug;
        this.modeName = modeName;
    }

    /** Code court conventionnel : HT2, LT4, etc. */
    public String shortCode() {
        return (high ? "HT" : "LT") + tier;
    }

    /**
     * Détermine si CE tier est "meilleur" que l'autre (à afficher en priorité).
     * Tier numérique plus petit = meilleur. À tier égal, "high" (HT) bat "low" (LT).
     */
    public boolean isBetterThan(PlayerTier other) {
        if (other == null) return true;
        if (this.tier != other.tier) {
            return this.tier < other.tier;
        }
        return this.high && !other.high;
    }

    /**
     * Parsing défensif : suppose une structure proche de celle vue dans
     * /api/v1/leaderboard et /api/protected/discord/users (tiers[].mode.slug/name).
     * Retourne null si l'objet ne correspond pas au format attendu.
     */
    public static PlayerTier fromJson(JsonObject obj) {
        if (!obj.has("tier") || obj.get("tier").isJsonNull() || !obj.has("mode")) {
            return null;
        }

        int tier = obj.get("tier").getAsInt();

        boolean high = true;
        if (obj.has("position") && !obj.get("position").isJsonNull()) {
            high = "high".equalsIgnoreCase(obj.get("position").getAsString());
        }

        boolean retired = obj.has("isRetired") && !obj.get("isRetired").isJsonNull()
                && obj.get("isRetired").getAsBoolean();

        JsonObject mode = obj.getAsJsonObject("mode");
        String slug = (mode.has("slug") && !mode.get("slug").isJsonNull())
                ? mode.get("slug").getAsString() : "unknown";
        String name = (mode.has("name") && !mode.get("name").isJsonNull())
                ? mode.get("name").getAsString() : slug;

        return new PlayerTier(tier, high, retired, slug, name);
    }
}