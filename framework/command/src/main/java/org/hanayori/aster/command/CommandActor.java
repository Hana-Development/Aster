package org.hanayori.aster.command;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.hanayori.aster.util.text.TextUtil;

/**
 * Whoever ran the command. Take it as a command method's first parameter.
 */
public record CommandActor(CommandSender sender) {

    public boolean isPlayer() {
        return this.sender instanceof Player;
    }

    public boolean isConsole() {
        return this.sender instanceof ConsoleCommandSender;
    }

    /**
     * The sender as a player; throws a {@link CommandException} shown to the sender if it isn't one.
     */
    public Player asPlayer() {
        if (this.sender instanceof Player player) {
            return player;
        }
        throw new CommandException("Only players can use this command.");
    }

    public void reply(Component message) {
        this.sender.sendMessage(message);
    }

    /**
     * Sends {@code message} parsed as MiniMessage.
     */
    public void reply(String message) {
        this.reply(TextUtil.colorize(message));
    }
}
