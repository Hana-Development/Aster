package org.hanayori.aster;

import io.papermc.paper.plugin.configuration.PluginMeta;
import org.hanayori.aster.plugin.Plugin;

public final class AsterPlugin extends Plugin {

    @Override
    public void onPluginEnable() {
        PluginMeta meta = this.getPluginMeta();
        this.getComponentLogger().info("Aster-{} enabled!", meta.getVersion());
    }
}
