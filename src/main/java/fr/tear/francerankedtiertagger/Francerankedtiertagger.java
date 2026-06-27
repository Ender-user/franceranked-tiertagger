package fr.tear.francerankedtiertagger;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Francerankedtiertagger implements ModInitializer {

    public static final String MOD_ID = "francerankedtiertagger";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Mod 100% client (environment: "client" dans fabric.mod.json), donc
        // pas de logique ici. Tout se passe dans FrancerankedtiertaggerClient.
        LOGGER.info("[FranceRanked Tier Tagger] Initialisation (commune).");
    }
}