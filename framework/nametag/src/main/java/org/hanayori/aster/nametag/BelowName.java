package org.hanayori.aster.nametag;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The line under a player's name: plain text, or a live Bukkit {@link Criteria} value followed by a title
 * (like vanilla's {@code 20 ❤}). Criteria lines refresh automatically when the value changes.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BelowName {

    private static final Set<String> SUPPORTED = Set.of("health", "food", "level", "xp", "armor", "air");

    /**
     * MiniMessage + PlaceholderAPI (resolved against the wearer)
     */
    String text;
    @Nullable Criteria criteria;
    /**
     * Fills {@code <value>} in a text line, {@code null} if unused
     */
    @Nullable Integer value;

    public static BelowName of(String text) {
        return new BelowName(text, null, null);
    }

    /**
     * @param text  same as {@link #of(String)}, with {@code <value>} replaced by {@code value},
     *              e.g. {@code of("<gold><value> coins", coins)}. Call {@code NameTagService#update} when it changes.
     */
    public static BelowName of(String text, int value) {
        return new BelowName(text, null, value);
    }

    /**
     * @param criteria one of HEALTH, FOOD, LEVEL, XP, ARMOR, AIR
     * @param title    shown after the value, same format as {@link #of(String)}. Use {@code <value>} to place
     *                 (and colour) the value yourself, e.g. {@code "<red><value> ❤"}
     */
    public static BelowName of(Criteria criteria, String title) {
        if (!SUPPORTED.contains(criteria.getName())) {
            throw new IllegalArgumentException("Unsupported criteria " + criteria.getName() + ", use one of " + SUPPORTED);
        }
        return new BelowName(title, criteria, null);
    }

    String render(Player target) {
        if (this.criteria == null) {
            return this.value == null ? this.text : this.text.replace("<value>", String.valueOf(this.value));
        }
        String value = String.valueOf(value(target, this.criteria.getName()));
        if (this.text.contains("<value>")) {
            return this.text.replace("<value>", value);
        }
        return value + (this.text.isEmpty() ? "" : " " + this.text);
    }

    static int value(Player target, String criteria) {
        return switch (criteria) {
            case "health" -> (int) Math.ceil(target.getHealth() + target.getAbsorptionAmount());   // same as vanilla
            case "food" -> target.getFoodLevel();
            case "level" -> target.getLevel();
            case "xp" -> target.getTotalExperience();
            case "armor" -> {
                AttributeInstance armor = target.getAttribute(Attribute.ARMOR);
                yield armor == null ? 0 : (int) armor.getValue();
            }
            case "air" -> target.getRemainingAir();
            default -> throw new IllegalStateException(criteria);
        };
    }
}
