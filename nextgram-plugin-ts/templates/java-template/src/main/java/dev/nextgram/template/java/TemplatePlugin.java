package dev.nextgram.template.java;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;

public final class TemplatePlugin extends AbstractNextGramPlugin implements NextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.logger().info("Java template loaded");
        context.contributions().addSettingsEntry(
                dev.nextgram.plugin.v1.ui.SettingsEntry.builder("main")
                        .title(dev.nextgram.plugin.v1.ui.LocalizedText.of("Java template"))
                        .build()
        );
    }
}
