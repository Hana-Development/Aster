package org.hanayori.aster.command;

import org.bukkit.command.CommandSender;

import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

@FunctionalInterface
public interface ParameterType<T> {

    T parse(CommandSender sender, String input);

    default Collection<String> suggest(CommandSender sender) {
        return List.of();
    }

    static <T> ParameterType<T> of(BiFunction<CommandSender, String, T> parse, Function<CommandSender, Collection<String>> suggest) {
        return new ParameterType<>() {
            @Override
            public T parse(CommandSender sender, String input) {
                return parse.apply(sender, input);
            }

            @Override
            public Collection<String> suggest(CommandSender sender) {
                return suggest.apply(sender);
            }
        };
    }
}
