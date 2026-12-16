package org.hanayori.aster.command;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.server.PluginDisableEvent;
import org.hanayori.aster.command.annotation.Command;
import org.hanayori.aster.command.annotation.CommandPermission;
import org.hanayori.aster.command.annotation.Cooldown;
import org.hanayori.aster.command.annotation.Default;
import org.hanayori.aster.command.annotation.Flag;
import org.hanayori.aster.command.annotation.Optional;
import org.hanayori.aster.command.annotation.Subcommand;
import org.hanayori.aster.command.annotation.Switch;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandServiceTest extends AsterTest {

    enum Mode {SURVIVAL, CREATIVE}

    @Command("kit")
    static class KitCommand {
        final List<String> calls = new ArrayList<>();

        @Subcommand("give")
        void give(Player sender, Player target, @Default("1") int amount, @Flag @Optional String name, @Switch boolean silent) {
            this.calls.add(sender.getName() + " gave " + target.getName() + " " + amount + " " + name + " " + silent);
        }

        @Subcommand("mode")
        void mode(Player sender, Mode mode) {
            this.calls.add("mode " + mode);
        }

        @Subcommand("say")
        void say(CommandActor actor, String message) {
            this.calls.add("say " + message);
        }

        @Subcommand("reset")
        @CommandPermission("kit.admin")
        void reset(Player sender) {
            this.calls.add("reset");
        }

        @Subcommand("claim")
        @Cooldown(10)
        void claim(Player sender) {
            this.calls.add("claim");
        }
    }

    private CommandService service;
    private KitCommand command;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        registerAster();
        this.service = new CommandService();
        this.command = new KitCommand();
        this.service.register(this.command);
        this.player = this.server.addPlayer("Alice");
        this.server.addPlayer("Bob");
    }

    private String message() {
        return PlainTextComponentSerializer.plainText().serialize(this.player.nextComponentMessage());
    }

    @Test
    void parsesPositionalsDefaultsFlagsAndSwitches() {
        this.player.performCommand("kit give Bob");
        this.player.performCommand("kit give me 3 --name starter -s");
        assertEquals(List.of("Alice gave Bob 1 null false", "Alice gave Alice 3 starter true"), this.command.calls);
    }

    @Test
    void enumsAndGreedyStrings() {
        this.player.performCommand("kit mode creative");
        this.player.performCommand("kit say hello there world");
        assertEquals(List.of("mode CREATIVE", "say hello there world"), this.command.calls);
    }

    @Test
    void badInputShowsAnError() {
        this.player.performCommand("kit give Nobody");
        assertEquals("Player 'Nobody' is not online.", this.message());
        this.player.performCommand("kit give Bob many");
        assertEquals("'many' is not a valid number.", this.message());
        this.player.performCommand("kit");
        assertTrue(this.message().startsWith("Usage: /kit <"));
        assertTrue(this.command.calls.isEmpty());
    }

    @Test
    void permissionIsChecked() {
        this.player.performCommand("kit reset");
        assertEquals("You don't have permission to use this command.", this.message());
        this.player.addAttachment(this.plugin, "kit.admin", true);
        this.player.performCommand("kit reset");
        assertEquals(List.of("reset"), this.command.calls);
    }

    @Test
    void cooldownBlocksRepeats() {
        this.player.performCommand("kit claim");
        this.player.performCommand("kit claim");
        assertEquals(List.of("claim"), this.command.calls);
        assertTrue(this.message().startsWith("You must wait 10s"));
    }

    @Test
    void tabCompletesSubcommandsAndArguments() {
        org.bukkit.command.Command kit = this.server.getCommandMap().getCommand("kit");
        assertEquals(List.of("give"), kit.tabComplete(this.player, "kit", new String[]{"gi"}));
        assertEquals(List.of("Bob"), kit.tabComplete(this.player, "kit", new String[]{"give", "B"}));
        assertEquals(List.of("creative"), kit.tabComplete(this.player, "kit", new String[]{"mode", "c"}));
    }

    @Test
    void disablingThePluginUnregisters() {
        this.service.onPluginDisable(new PluginDisableEvent(this.plugin));
        assertNull(this.server.getCommandMap().getCommand("kit"));
        assertNull(this.server.getCommandMap().getCommand("aster:kit"));
    }
}
