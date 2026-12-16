package org.hanayori.aster.util.text;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Converts between MiniMessage strings and Adventure components.
 */
@UtilityClass
public class TextUtil {

    private final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    /**
     * @param message the MiniMessage text, or {@code null}
     * @return the parsed component, or an empty one for {@code null}
     */
    public @NotNull Component colorize(@Nullable String message) {
        return message == null ? Component.empty() : MINI_MESSAGE.deserialize(message);
    }

    /**
     * @param message   the MiniMessage text
     * @param resolvers placeholders and custom tags to resolve
     * @return the parsed component
     */
    public @NotNull Component colorize(@NotNull String message, @NotNull TagResolver... resolvers) {
        return MINI_MESSAGE.deserialize(message, resolvers);
    }

    /**
     * @param message   the MiniMessage text
     * @param resolvers placeholders and custom tags to resolve
     * @return the parsed component
     */
    public @NotNull Component colorize(@NotNull String message, @NotNull List<TagResolver> resolvers) {
        return MINI_MESSAGE.deserialize(message, TagResolver.resolver(resolvers));
    }

    /**
     * Parses every line, skipping {@code null} ones.
     *
     * @param messages  the MiniMessage lines
     * @param resolvers placeholders and custom tags to resolve
     * @return the parsed components
     */
    public @NotNull List<Component> colorize(@NotNull List<String> messages, @NotNull List<TagResolver> resolvers) {
        TagResolver resolver = TagResolver.resolver(resolvers);
        return messages.stream()
            .filter(Objects::nonNull)
            .map(message -> MINI_MESSAGE.deserialize(message, resolver))
            .toList();
    }

    /**
     * @param component the component
     * @return the component as MiniMessage text
     */
    public @NotNull String toMiniMessage(@NotNull Component component) {
        return MINI_MESSAGE.serialize(component);
    }

    /**
     * @param component the component
     * @return the component's text with all formatting removed
     */
    public @NotNull String toPlainText(@NotNull Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    /**
     * @param lines the lines
     * @return the lines joined with MiniMessage {@code <newline>} tags
     */
    public @NotNull String joinLines(@NotNull String... lines) {
        return String.join("<newline>", lines);
    }

    /**
     * @param color the color
     * @return a MiniMessage hex color tag, e.g. {@code <#ff0000>}
     */
    public @NotNull String colorTag(@NotNull TextColor color) {
        return "<" + color.asHexString() + ">";
    }
}
