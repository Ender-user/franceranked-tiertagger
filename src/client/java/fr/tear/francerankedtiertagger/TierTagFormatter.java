package fr.tear.francerankedtiertagger;

import fr.tear.francerankedtiertagger.api.PlayerTier;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Map;

/**
 * Construit le tag coloré + icône de mode à afficher à côté du pseudo.
 * Les icônes sont des caractères de la police custom "modes.json",
 * chaque slug de mode étant mappé à un caractère Unicode privé (\uE000+).
 */
public final class TierTagFormatter {

    private TierTagFormatter() {}

    private static final Identifier MODES_FONT =
            Identifier.of(Francerankedtiertagger.MOD_ID, "modes");

    // Mapping slug -> caractère Unicode privé (doit correspondre exactement
    // à l'ordre défini dans assets/francerankedtiertagger/font/modes.json)
    private static final Map<String, Character> MODE_CHARS = Map.of(
            "crystal",  '\uE000',
            "sword",    '\uE001',
            "uhc",      '\uE002',
            "nethpot",  '\uE003',
            "pot",      '\uE004',
            "smp",      '\uE005',
            "axe",      '\uE006',
            "diasmp",   '\uE007',
            "mace",     '\uE008'
    );

    public static PlayerTier pickBestTier(List<PlayerTier> tiers) {
        PlayerTier best = null;
        for (PlayerTier candidate : tiers) {
            if (candidate.retired) continue;
            if (candidate.isBetterThan(best)) {
                best = candidate;
            }
        }
        return best;
    }

    public static Formatting colorFor(int tier) {
        return switch (tier) {
            case 1 -> Formatting.RED;
            case 2 -> Formatting.GOLD;
            case 3 -> Formatting.YELLOW;
            case 4 -> Formatting.GREEN;
            default -> Formatting.AQUA;
        };
    }

    /**
     * Construit le tag complet : [icône tier] ex: " ⚔ HT2 "
     * Si le mode n'a pas d'icône mappée, affiche juste le code tier sans icône.
     */
    public static MutableText buildTag(PlayerTier best) {
        Formatting color = colorFor(best.tier);
        MutableText tag = Text.empty();

        Character iconChar = MODE_CHARS.get(best.modeSlug);
        if (iconChar != null) {
            // Caractère de la police custom, affiché dans la couleur du tier
            MutableText icon = Text.literal(String.valueOf(iconChar))
                    .setStyle(Style.EMPTY
                            .withFont(MODES_FONT)
                            .withColor(Formatting.WHITE));
            tag.append(icon);
            tag.append(Text.literal(" ").formatted(Formatting.RESET));
        }

        tag.append(Text.literal(best.shortCode() + " ").formatted(color));
        return tag;
    }
}