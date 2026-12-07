/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.RuleRunResult;
import dev.nextgram.plugin.v1.capabilities.RuleStatus;

public interface Automation {

    Registration addRule(AutomationRule rule);

    List<RuleStatus> rules();

    void setRuleEnabled(String ruleId, boolean enabled);

    void removeRule(String ruleId);

    CompletableFuture<RuleRunResult> runRule(String ruleId);
}
