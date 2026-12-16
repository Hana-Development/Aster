package org.hanayori.aster.nametag;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.List;

/**
 * The client's own name tag modified with a team.
 */
@Value
@Builder
public class NameTag {

    /**
     * Shown around the player's real name. PlaceholderAPI {@code %placeholders%} resolve against the wearer
     * each time the tag is sent; call {@code NameTagService#update} to refresh them.
     */
    String prefix;
    String suffix;
    /**
     * Colour of the player's name, {@code null} for white
     */
    NamedTextColor color;
    @Singular
    List<TagResolver> tagResolvers;

    public static NameTag of(String prefix, String suffix) {
        return builder().prefix(prefix).suffix(suffix).build();
    }
}
