package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ContactSnapshot;
import dev.nextgram.plugin.v1.capabilities.ContactsPage;

public class PluginContactsPermissionTest {

    @Test
    public void requiresThePluginPermission() throws Exception {
        PluginContactsImpl contacts = contacts(false, granted(), source());
        assertEquals("E_PERMISSION", errorCode(contacts.list(0, 10)));
    }

    @Test
    public void requiresTheAndroidPermission() throws Exception {
        FakeSource source = source();
        PluginContactsImpl contacts = new PluginContactsImpl(
                "test.contacts", granted(Permissions.CONTACTS_READ), new PluginAuditLog(),
                () -> CompletableFuture.completedFuture(false), source);
        assertEquals("E_PERMISSION", errorCode(contacts.list(0, 10)));
        assertFalse(source.called);
    }

    @Test
    public void normalizesPhoneNumbers() {
        assertEquals("+15551234567", PluginContactsImpl.normalizePhone("+1 (555) 123-45-67"));
        assertEquals("15551234567", PluginContactsImpl.normalizePhone("1 555 123 4567"));
        assertEquals("+442071838750", PluginContactsImpl.normalizePhone("0044 20 7183 8750"));
        assertEquals("", PluginContactsImpl.normalizePhone("not a number"));
        assertEquals("", PluginContactsImpl.normalizePhone(null));
    }

    @Test
    public void clampsPagingAndReturnsBoundedContacts() throws Exception {
        FakeSource source = source();
        PluginContactsImpl contacts = contacts(true, granted(Permissions.CONTACTS_READ), source);
        ContactsPage page = get(contacts.list(20_000, 10_000));
        assertEquals(100, source.limit);
        assertEquals(10_000, source.offset);
        assertEquals(1, page.contacts().size());
        ContactSnapshot contact = page.contacts().get(0);
        assertEquals(7L, contact.id());
        assertEquals("Ada", contact.displayName());
        assertEquals(Collections.singletonList("+15551234567"), contact.phoneNumbers());
    }

    @Test
    public void boundsContactFields() {
        ContactSnapshot contact = new ContactSnapshot(
                1L,
                repeat('n', 300),
                Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9"));
        assertEquals(256, contact.displayName().length());
        assertEquals(8, contact.phoneNumbers().size());
    }

    @Test
    public void rechecksThePluginPermissionAfterTheAndroidPrompt() throws Exception {
        FakeSource source = source();
        FakePermissions permissions = granted(Permissions.CONTACTS_READ);
        CompletableFuture<Boolean> prompt = new CompletableFuture<>();
        PluginContactsImpl contacts = new PluginContactsImpl(
                "test.contacts", permissions, new PluginAuditLog(), () -> prompt, source);

        CompletableFuture<ContactsPage> result = contacts.list(0, 10);
        permissions.revoke(Permissions.CONTACTS_READ);
        prompt.complete(true);

        assertEquals("E_PERMISSION", errorCode(result));
        assertFalse(source.called);
    }

    @Test
    public void closeDuringThePermissionPromptCompletesTheFuture() throws Exception {
        FakeSource source = source();
        CompletableFuture<Boolean> prompt = new CompletableFuture<>();
        PluginContactsImpl contacts = new PluginContactsImpl(
                "test.contacts", granted(Permissions.CONTACTS_READ), new PluginAuditLog(),
                () -> prompt, source);

        CompletableFuture<ContactsPage> result = contacts.list(0, 10);
        contacts.close();
        prompt.complete(true);

        assertEquals("E_UNSUPPORTED", errorCode(result));
        assertFalse(source.called);
    }

    private static PluginContactsImpl contacts(
            boolean androidGranted,
            PluginPermissions permissions,
            FakeSource source
    ) {
        return new PluginContactsImpl(
                "test.contacts", permissions, new PluginAuditLog(),
                () -> CompletableFuture.completedFuture(androidGranted), source);
    }

    private static FakeSource source() {
        return new FakeSource(page());
    }

    private static ContactsPage page() {
        return new ContactsPage(
                Collections.singletonList(new ContactSnapshot(
                        7L, "Ada", Collections.singletonList("+15551234567"))),
                0, false);
    }

    private static String repeat(char value, int count) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < count; index++) {
            result.append(value);
        }
        return result.toString();
    }

    private static FakePermissions granted(String... values) {
        return new FakePermissions(new LinkedHashSet<>(Arrays.asList(values)));
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    private static String errorCode(CompletableFuture<?> future) throws Exception {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            throw new AssertionError("unreachable");
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (!(cause instanceof PluginFormatException)) {
                throw new AssertionError(cause);
            }
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static final class FakeSource implements PluginContactsImpl.Source {

        private final ContactsPage page;
        private volatile boolean called;
        private volatile int offset;
        private volatile int limit;

        FakeSource(ContactsPage page) {
            this.page = page;
        }

        @Override
        public ContactsPage load(int offset, int limit) {
            called = true;
            this.offset = offset;
            this.limit = limit;
            return page;
        }
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted;

        FakePermissions(Set<String> granted) {
            this.granted = granted;
        }

        void revoke(String permission) {
            granted.remove(permission);
        }

        @Override
        public boolean isGranted(String permission) {
            return granted.contains(permission);
        }

        @Override
        public void require(String permission) throws PermissionDeniedException {
            if (!granted.contains(permission)) {
                throw new PermissionDeniedException(permission);
            }
        }

        @Override
        public Set<String> granted() {
            return Collections.unmodifiableSet(granted);
        }
    }
}
