package dev.nextgram.plugin.host;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.automation.AutomationEngine;
import dev.nextgram.plugin.automation.RuleMatcher;
import dev.nextgram.plugin.v1.Automation;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.RuleRunResult;
import dev.nextgram.plugin.v1.capabilities.RuleStatus;

public final class PluginAutomationImpl implements Automation {

    private final String pluginId;
    private final PluginPermissions permissions;
    private final AutomationEngine engine;

    public PluginAutomationImpl(
            String pluginId,
            PluginPermissions permissions,
            AutomationEngine engine
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.engine = engine;
    }

    @Override
    public Registration addRule(AutomationRule rule) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        return engine.addRule(rule);
    }

    @Override
    public List<RuleStatus> rules() {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        return engine.listRules();
    }

    @Override
    public void setRuleEnabled(String ruleId, boolean enabled) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        engine.setRuleEnabled(ruleId, enabled);
    }

    @Override
    public void removeRule(String ruleId) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        engine.removeRule(ruleId);
    }

    @Override
    public CompletableFuture<RuleRunResult> runRule(String ruleId) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        RuleMatcher.MatchContext context = engine.manualContext(ruleId);
        return engine.runRule(ruleId, context);
    }

    public String pluginId() {
        return pluginId;
    }
}
