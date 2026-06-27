package fr.tear.francerankedtiertagger;

import fr.tear.francerankedtiertagger.api.FranceRankedApi;
import fr.tear.francerankedtiertagger.cache.TierCache;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class FrancerankedtiertaggerClient implements ClientModInitializer {

    public static final FranceRankedApi API = new FranceRankedApi();
    public static final TierCache TIER_CACHE = new TierCache(API);
    public static final DisplayModeState DISPLAY_MODE = new DisplayModeState();

    private static KeyBinding cycleModeKey;

    // Catégorie "Divers" standard de Minecraft, définie comme un record
    // KeyBinding.Category depuis 1.21.11.
    private static final KeyBinding.Category CATEGORY =
            new KeyBinding.Category(Identifier.of(Francerankedtiertagger.MOD_ID, "keys"));

    @Override
    public void onInitializeClient() {
        Francerankedtiertagger.LOGGER.info("[FranceRanked Tier Tagger] Initialisation côté client.");

        API.fetchModes().thenAccept(DISPLAY_MODE::setModes);

        cycleModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.francerankedtiertagger.cycle_mode",
                InputUtil.Type.KEYSYM,
                InputUtil.UNKNOWN_KEY.getCode(),
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (cycleModeKey.wasPressed()) {
                String label = DISPLAY_MODE.cycle();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("[FranceRanked] Mode affiché : ").formatted(Formatting.GOLD)
                                    .append(Text.literal(label).formatted(Formatting.WHITE)),
                            true
                    );
                }
            }
        });
    }
}