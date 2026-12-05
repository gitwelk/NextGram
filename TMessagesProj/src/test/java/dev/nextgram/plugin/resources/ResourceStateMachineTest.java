package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.HapticRole;
import dev.nextgram.plugin.v1.host.MotionRole;
import dev.nextgram.plugin.v1.host.ResourceKind;
import dev.nextgram.plugin.v1.host.ResourceState;

public class ResourceStateMachineTest {

    private static final ResourceValidator.AssetSource NO_ASSETS = new ResourceValidator.AssetSource() {
        @Override
        public long size(String path) throws IOException {
            throw new IOException("missing");
        }

        @Override
        public byte[] read(String path, int maxBytes) throws IOException {
            throw new IOException("missing");
        }
    };

    @Test
    public void stacksProvidersAndRestoresDeterministically() {
        ResourceStateMachine machine = machine();
        AppResources first = AppResources.builder().string("app.name", "First").build();
        AppResources second = AppResources.builder().string("app.name", "Second").build();

        assertTrue(machine.apply("a", first, 100).success());
        assertTrue(machine.apply("b", second, 200).success());
        assertEquals("b", machine.active().providerPluginId());

        assertTrue(machine.reset("b"));
        assertEquals("a", machine.active().providerPluginId());
        assertEquals(100, machine.active().appliedAt());

        assertTrue(machine.reset("a"));
        assertFalse(machine.active().active());
        assertEquals("", machine.active().providerPluginId());
    }

    @Test
    public void validationFailureAppliesNothing() {
        ResourceStateMachine machine = machine();
        AppResources invalid = AppResources.builder().string("app.name", "<b>Nope</b>").build();

        ResourceStateMachine.ApplyResult result = machine.apply("a", invalid, 100);

        assertFalse(result.success());
        assertEquals(ResourceValidator.ERROR_CODE, result.errorCode());
        assertEquals(ResourceKind.STRINGS, result.kind());
        assertFalse(machine.isActive("a"));
    }

    @Test
    public void derivesKindsFromNonEmptyResources() {
        ResourceStateMachine machine = machine();
        AppResources resources = AppResources.builder()
                .fontScale(1.2f)
                .string("settings.title", "Settings")
                .haptic(HapticRole.SELECTION, new int[]{10, 20})
                .motion(MotionRole.FAST, 120, 0.5f)
                .chrome(0xff000000, 0xff000000, true)
                .build();

        assertTrue(machine.apply("a", resources, 100).success());
        Set<ResourceKind> kinds = machine.active().kinds();
        assertTrue(kinds.contains(ResourceKind.FONT));
        assertTrue(kinds.contains(ResourceKind.STRINGS));
        assertTrue(kinds.contains(ResourceKind.HAPTICS));
        assertTrue(kinds.contains(ResourceKind.MOTION));
        assertTrue(kinds.contains(ResourceKind.CHROME));
    }

    @Test
    public void discardsStaleSequences() {
        AtomicLong sequence = new AtomicLong(7);
        ResourceStateMachine machine = new ResourceStateMachine(validator(), sequence::get);
        machine.complete(7);
        AppResources resources = AppResources.builder().string("app.name", "Stale").build();

        ResourceStateMachine.ApplyResult result = machine.apply("a", resources, 100);

        assertFalse(result.success());
        assertEquals(ResourceStateMachine.ERROR_STALE_SEQUENCE, result.errorCode());
        assertFalse(machine.isActive("a"));
    }

    @Test
    public void changeSinkReceivesApplyAndResetProviders() {
        ResourceStateMachine machine = machine();
        List<String> providers = new ArrayList<>();
        List<Set<ResourceKind>> kinds = new ArrayList<>();
        machine.setChangeSink((provider, changedKinds) -> {
            providers.add(provider);
            kinds.add(changedKinds);
        });

        machine.apply("a", AppResources.builder().fontScale(1.2f).string("app.name", "A").build(), 100);
        machine.reset("a");

        assertEquals(List.of("a", "a"), providers);
        assertTrue(kinds.get(0).contains(ResourceKind.FONT));
        assertTrue(kinds.get(0).contains(ResourceKind.STRINGS));
        assertTrue(kinds.get(1).contains(ResourceKind.FONT));
    }

    @Test
    public void resetAllEmitsOneEventPerProvider() {
        ResourceStateMachine machine = machine();
        machine.apply("a", AppResources.builder().fontScale(1.2f).build(), 100);
        machine.apply("b", AppResources.builder().string("app.name", "B").build(), 200);
        List<String> providers = new ArrayList<>();
        List<Set<ResourceKind>> kinds = new ArrayList<>();
        machine.setChangeSink((provider, changedKinds) -> {
            providers.add(provider);
            assertFalse(machine.isActive());
            kinds.add(changedKinds);
        });

        machine.resetAll();

        assertEquals(List.of("b", "a"), providers);
        assertTrue(kinds.get(0).contains(ResourceKind.STRINGS));
        assertTrue(kinds.get(1).contains(ResourceKind.FONT));
    }

    @Test
    public void providerBelowFollowsStackOrder() {
        ResourceStateMachine machine = machine();
        AppResources first = AppResources.builder().string("app.name", "First").build();
        AppResources second = AppResources.builder().string("app.name", "Second").build();
        machine.apply("a", first, 100);
        machine.apply("b", second, 200);

        ResourceState state = machine.providerBelow("b");
        assertTrue(state.active());
        assertEquals("a", state.providerPluginId());
        assertFalse(machine.providerBelow("a").active());
        assertEquals("b", machine.providerBelow("unknown").providerPluginId());
        assertEquals("First", machine.resourcesBelow("b").strings().get("app.name"));
    }

    private static ResourceStateMachine machine() {
        return new ResourceStateMachine(validator());
    }

    private static ResourceValidator validator() {
        return new ResourceValidator(NO_ASSETS);
    }
}
