package fr.tear.francerankedtiertagger.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import fr.tear.francerankedtiertagger.Francerankedtiertagger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Client HTTP minimal pour l'API publique de FranceRanked.fr.
 * Tous les appels utilisés ici sont publics (aucune authentification requise).
 * Doc : https://franceranked.fr/openapi
 */
public class FranceRankedApi {

    private static final String BASE_URL = "https://franceranked.fr";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /**
     * Récupère la liste des tiers (tous modes confondus) d'un joueur via son UUID.
     * Endpoint : GET /api/v1/profiles/{uuid}/rankings
     *
     * Retourne une liste vide (jamais null) si le joueur n'est pas classé ou en cas d'erreur.
     */
    public CompletableFuture<List<PlayerTier>> fetchPlayerTiers(UUID uuid) {
        String url = BASE_URL + "/api/v1/profiles/" + uuid + "/rankings";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() == 404) {
                        // Joueur inconnu sur FranceRanked : pas une erreur, juste aucun tier.
                        return List.<PlayerTier>of();
                    }
                    if (response.statusCode() != 200) {
                        Francerankedtiertagger.LOGGER.warn(
                                "[FranceRanked Tier Tagger] Réponse inattendue ({}) pour {}",
                                response.statusCode(), url);
                        return List.<PlayerTier>of();
                    }
                    return parseTiers(response.body());
                })
                .exceptionally(throwable -> {
                    Francerankedtiertagger.LOGGER.warn(
                            "[FranceRanked Tier Tagger] Échec de la requête vers {} : {}",
                            url, throwable.getMessage());
                    return List.of();
                });
    }

    /**
     * Récupère la liste des modes actifs (pour le cycle de touche).
     * Endpoint : GET /api/v1/modes/
     */
    public CompletableFuture<List<ModeInfo>> fetchModes() {
        String url = BASE_URL + "/api/v1/modes/";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        Francerankedtiertagger.LOGGER.warn(
                                "[FranceRanked Tier Tagger] Impossible de récupérer /modes ({}).",
                                response.statusCode());
                        return List.<ModeInfo>of();
                    }
                    return parseModes(response.body());
                })
                .exceptionally(throwable -> {
                    Francerankedtiertagger.LOGGER.warn(
                            "[FranceRanked Tier Tagger] Échec de la requête vers {} : {}",
                            url, throwable.getMessage());
                    return List.of();
                });
    }

    /**
     * Récupère la config de branding (notamment les icônes par mode).
     * Endpoint : GET /api/v1/branding
     */
    public CompletableFuture<BrandingInfo> fetchBranding() {
        String url = BASE_URL + "/api/v1/branding";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        Francerankedtiertagger.LOGGER.warn(
                                "[FranceRanked Tier Tagger] Impossible de récupérer /branding ({}).",
                                response.statusCode());
                        return new BrandingInfo();
                    }
                    try {
                        JsonElement root = JsonParser.parseString(response.body());
                        if (root.isJsonObject()) {
                            return BrandingInfo.fromJson(root.getAsJsonObject());
                        }
                    } catch (Exception e) {
                        Francerankedtiertagger.LOGGER.warn(
                                "[FranceRanked Tier Tagger] Erreur de parsing JSON (branding) : {}", e.getMessage());
                    }
                    return new BrandingInfo();
                })
                .exceptionally(throwable -> {
                    Francerankedtiertagger.LOGGER.warn(
                            "[FranceRanked Tier Tagger] Échec de la requête vers {} : {}",
                            url, throwable.getMessage());
                    return new BrandingInfo();
                });
    }

    /**
     * Télécharge les octets bruts d'une image d'icône. Accepte une URL absolue
     * (http/https) ou un chemin relatif au site FranceRanked (ex: "/icons/x.png").
     * Retourne null en cas d'échec (URL invalide, 404, timeout...).
     */
    public CompletableFuture<byte[]> fetchIconBytes(String urlOrPath) {
        String resolvedUrl = resolveUrl(urlOrPath);
        if (resolvedUrl == null) {
            return CompletableFuture.completedFuture(null);
        }

        HttpRequest request;
        try {
            request = HttpRequest.newBuilder()
                    .uri(URI.create(resolvedUrl))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
        } catch (Exception e) {
            Francerankedtiertagger.LOGGER.warn(
                    "[FranceRanked Tier Tagger] URL d'icône invalide : {}", urlOrPath);
            return CompletableFuture.completedFuture(null);
        }

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        Francerankedtiertagger.LOGGER.warn(
                                "[FranceRanked Tier Tagger] Icône non récupérable ({}) : {}",
                                response.statusCode(), resolvedUrl);
                        return null;
                    }
                    return response.body();
                })
                .exceptionally(throwable -> {
                    Francerankedtiertagger.LOGGER.warn(
                            "[FranceRanked Tier Tagger] Échec du téléchargement d'icône {} : {}",
                            resolvedUrl, throwable.getMessage());
                    return null;
                });
    }

    private String resolveUrl(String urlOrPath) {
        if (urlOrPath == null || urlOrPath.isBlank()) {
            return null;
        }
        if (urlOrPath.startsWith("http://") || urlOrPath.startsWith("https://")) {
            return urlOrPath;
        }
        if (urlOrPath.startsWith("/")) {
            return BASE_URL + urlOrPath;
        }
        // Valeur qui ne ressemble pas à une URL exploitable (ex: nom d'icône/emoji) :
        // on ne tente pas de la télécharger.
        return null;
    }

    /**
     * Parse défensivement la réponse de /rankings. La spec OpenAPI publique ne documente
     * pas exactement le schéma de cet endpoint ; on accepte donc soit un tableau JSON direct,
     * soit un objet contenant une clé "tiers" avec le tableau dedans.
     */
    private List<PlayerTier> parseTiers(String body) {
        List<PlayerTier> result = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(body);
            JsonArray array;

            if (root.isJsonArray()) {
                array = root.getAsJsonArray();
            } else if (root.isJsonObject() && root.getAsJsonObject().has("tiers")
                    && root.getAsJsonObject().get("tiers").isJsonArray()) {
                array = root.getAsJsonObject().getAsJsonArray("tiers");
            } else {
                Francerankedtiertagger.LOGGER.warn(
                        "[FranceRanked Tier Tagger] Format de réponse /rankings non reconnu, ignoré.");
                return result;
            }

            for (JsonElement element : array) {
                if (!element.isJsonObject()) continue;
                PlayerTier tier = PlayerTier.fromJson(element.getAsJsonObject());
                if (tier != null) {
                    result.add(tier);
                }
            }
        } catch (Exception e) {
            Francerankedtiertagger.LOGGER.warn(
                    "[FranceRanked Tier Tagger] Erreur de parsing JSON : {}", e.getMessage());
        }
        return result;
    }

    private List<ModeInfo> parseModes(String body) {
        List<ModeInfo> result = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(body);
            if (!root.isJsonArray()) {
                Francerankedtiertagger.LOGGER.warn(
                        "[FranceRanked Tier Tagger] Format de réponse /modes non reconnu, ignoré.");
                return result;
            }
            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                ModeInfo mode = ModeInfo.fromJson(element.getAsJsonObject());
                if (mode != null) {
                    result.add(mode);
                }
            }
        } catch (Exception e) {
            Francerankedtiertagger.LOGGER.warn(
                    "[FranceRanked Tier Tagger] Erreur de parsing JSON (modes) : {}", e.getMessage());
        }
        return result;
    }
}