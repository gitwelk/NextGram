package dev.nextgram.plugin.resources;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.ResourceKind;
import dev.nextgram.plugin.v1.host.ResourceState;

public final class ResourceStateMachine {

    public static final String ERROR_STALE_SEQUENCE = "E_STALE_SEQUENCE";
    public static final String ERROR_INVALID_ARGUMENT = "E_INVALID_ARGUMENT";

    public interface ChangeSink {
        void onResourcesChanged(String providerPluginId, Set<ResourceKind> kinds);
    }

    public static final class ApplyResult {

        private final boolean success;
        private final long sequence;
        private final String errorCode;
        private final String message;
        private final ResourceKind kind;
        private final String role;

        private ApplyResult(
                boolean success,
                long sequence,
                String errorCode,
                String message,
                ResourceKind kind,
                String role
        ) {
            this.success = success;
            this.sequence = sequence;
            this.errorCode = errorCode;
            this.message = message;
            this.kind = kind;
            this.role = role;
        }

        public static ApplyResult success(long sequence) {
            return new ApplyResult(true, sequence, "", "", null, "");
        }

        public static ApplyResult failure(
                long sequence,
                String errorCode,
                String message,
                ResourceKind kind,
                String role
        ) {
            return new ApplyResult(false, sequence, errorCode, message, kind, role != null ? role : "");
        }

        public boolean success() {
            return success;
        }

        public long sequence() {
            return sequence;
        }

        public String errorCode() {
            return errorCode;
        }

        public String message() {
            return message;
        }

        public ResourceKind kind() {
            return kind;
        }

        public String role() {
            return role;
        }
    }

    private static final class Entry {

        private final String pluginId;
        private final AppResources resources;
        private final Set<ResourceKind> kinds;
        private final long appliedAt;
        private final long sequence;

        private Entry(
                String pluginId,
                AppResources resources,
                Set<ResourceKind> kinds,
                long appliedAt,
                long sequence
        ) {
            this.pluginId = pluginId;
            this.resources = resources;
            this.kinds = kinds;
            this.appliedAt = appliedAt;
            this.sequence = sequence;
        }
    }

    private final ResourceValidator validator;
    private final Map<String, ResourceValidator> validators = new LinkedHashMap<>();
    private final LongSupplier sequences;
    private final List<Entry> stack = new ArrayList<>();
    private long completedSequence;
    private volatile ChangeSink changeSink;

    public ResourceStateMachine(ResourceValidator validator) {
        this(validator, counter());
    }

    public ResourceStateMachine(ResourceValidator validator, LongSupplier sequences) {
        if (validator == null) {
            throw new IllegalArgumentException("Validator is required");
        }
        if (sequences == null) {
            throw new IllegalArgumentException("Sequence supplier is required");
        }
        this.validator = validator;
        this.sequences = sequences;
    }

    public synchronized void registerValidator(String pluginId, ResourceValidator pluginValidator) {
        if (pluginId == null || pluginId.isBlank() || pluginValidator == null) {
            return;
        }
        validators.put(pluginId, pluginValidator);
    }

    public synchronized void unregisterValidator(String pluginId) {
        validators.remove(pluginId);
    }

    public void setChangeSink(ChangeSink changeSink) {
        this.changeSink = changeSink;
    }

    private ResourceValidator validatorFor(String pluginId) {
        ResourceValidator pluginValidator = validators.get(pluginId);
        return pluginValidator != null ? pluginValidator : validator;
    }

    public ApplyResult apply(String pluginId, AppResources resources, long now) {
        String providerId;
        Set<ResourceKind> kinds;
        long appliedSequence;
        synchronized (this) {
            if (pluginId == null || pluginId.isBlank() || resources == null) {
                return ApplyResult.failure(0, ERROR_INVALID_ARGUMENT, "Plugin id and resources are required", null, "");
            }
            ResourceValidator.Result validation = validatorFor(pluginId).validate(resources);
            if (!validation.ok()) {
                return ApplyResult.failure(
                        0,
                        validation.code(),
                        validation.message(),
                        validation.kind(),
                        validation.role()
                );
            }
            long sequence = sequences.getAsLong();
            if (sequence <= completedSequence) {
                return ApplyResult.failure(
                        sequence,
                        ERROR_STALE_SEQUENCE,
                        "A newer resource apply already completed",
                        null,
                        ""
                );
            }
            Entry entry = new Entry(pluginId, resources, kindsOf(resources), now, sequence);
            remove(pluginId);
            stack.add(0, entry);
            providerId = pluginId;
            kinds = entry.kinds;
            appliedSequence = sequence;
        }
        notifyChanged(providerId, kinds);
        return ApplyResult.success(appliedSequence);
    }

    public boolean reset(String pluginId) {
        Set<ResourceKind> kinds;
        boolean removed;
        synchronized (this) {
            kinds = kindsOf(pluginId);
            removed = remove(pluginId);
        }
        if (removed) {
            notifyChanged(pluginId, kinds);
        }
        return removed;
    }

    public void resetAll() {
        List<Entry> removed;
        synchronized (this) {
            if (stack.isEmpty()) {
                return;
            }
            removed = new ArrayList<>(stack);
            stack.clear();
        }
        for (Entry entry : removed) {
            notifyChanged(entry.pluginId, entry.kinds);
        }
    }

    public synchronized ResourceState active() {
        return stack.isEmpty() ? inactive() : stateOf(stack.get(0));
    }

    public synchronized boolean isActive(String pluginId) {
        return indexOf(pluginId) >= 0;
    }

    public synchronized boolean isActive() {
        return !stack.isEmpty();
    }

    public synchronized ResourceState providerBelow(String pluginId) {
        int index = indexOf(pluginId);
        if (index < 0) {
            return active();
        }
        return index + 1 < stack.size() ? stateOf(stack.get(index + 1)) : inactive();
    }

    public synchronized AppResources activeResources() {
        return stack.isEmpty() ? null : stack.get(0).resources;
    }

    public synchronized AppResources resourcesBelow(String pluginId) {
        int index = indexOf(pluginId);
        int next = index < 0 ? 0 : index + 1;
        return next < stack.size() ? stack.get(next).resources : null;
    }

    public synchronized void complete(long sequence) {
        if (sequence > completedSequence) {
            completedSequence = sequence;
        }
    }

    private Set<ResourceKind> kindsOf(String pluginId) {
        int index = indexOf(pluginId);
        return index >= 0 ? stack.get(index).kinds : Collections.emptySet();
    }

    private void notifyChanged(String providerPluginId, Set<ResourceKind> kinds) {
        ChangeSink sink = changeSink;
        if (sink != null) {
            sink.onResourcesChanged(providerPluginId, kinds);
        }
    }

    private boolean remove(String pluginId) {
        if (pluginId == null) {
            return false;
        }
        boolean removed = false;
        for (int index = stack.size() - 1; index >= 0; index--) {
            if (stack.get(index).pluginId.equals(pluginId)) {
                stack.remove(index);
                removed = true;
            }
        }
        return removed;
    }

    private int indexOf(String pluginId) {
        if (pluginId == null) {
            return -1;
        }
        for (int index = 0; index < stack.size(); index++) {
            if (stack.get(index).pluginId.equals(pluginId)) {
                return index;
            }
        }
        return -1;
    }

    private static ResourceState stateOf(Entry entry) {
        return new ResourceState(true, entry.pluginId, entry.kinds, entry.appliedAt);
    }

    private static ResourceState inactive() {
        return new ResourceState(false, "", Collections.emptySet(), 0);
    }

    private static Set<ResourceKind> kindsOf(AppResources resources) {
        Set<ResourceKind> kinds = new LinkedHashSet<>();
        if (!resources.fonts().isEmpty() || resources.fontScale() != 0f) {
            kinds.add(ResourceKind.FONT);
        }
        if (!resources.sounds().isEmpty()) {
            kinds.add(ResourceKind.SOUND);
        }
        if (resources.wallpaper() != null) {
            kinds.add(ResourceKind.WALLPAPER);
        }
        if (!resources.icons().isEmpty()) {
            kinds.add(ResourceKind.ICON);
        }
        if (!resources.strings().isEmpty()) {
            kinds.add(ResourceKind.STRINGS);
        }
        if (!resources.haptics().isEmpty()) {
            kinds.add(ResourceKind.HAPTICS);
        }
        if (!resources.motions().isEmpty()) {
            kinds.add(ResourceKind.MOTION);
        }
        if (resources.hasChrome()) {
            kinds.add(ResourceKind.CHROME);
        }
        return Collections.unmodifiableSet(kinds);
    }

    private static LongSupplier counter() {
        AtomicLong value = new AtomicLong();
        return value::incrementAndGet;
    }
}
