package org.hanayori.aster.command;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.command.annotation.Command;
import org.hanayori.aster.command.annotation.Subcommand;
import org.hanayori.aster.component.Service;

@Service
@Command("aster")
public class AsterCommand {

    private final JavaPlugin plugin;

    public AsterCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Subcommand("version")
    public void version(CommandSender sender) {
        sender.sendRichMessage("<#7B52AB>Aster <#DFC7ED>v" + this.plugin.getPluginMeta().getVersion());
    }
}
