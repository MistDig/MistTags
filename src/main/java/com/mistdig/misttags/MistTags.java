package com.mistdig.misttags;

import org.bukkit.plugin.java.JavaPlugin;

public final class MistTags extends JavaPlugin {
    private MistTagsRuntime runtime;

    @Override
    public void onEnable() {
        runtime = new MistTagsRuntime(this);
        runtime.enable();
    }

    @Override
    public void onDisable() {
        if (runtime == null) return;
        try {
            runtime.disable();
        } finally {
            runtime = null;
        }
    }
}
