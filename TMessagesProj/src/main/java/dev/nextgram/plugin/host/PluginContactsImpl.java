package dev.nextgram.plugin.host;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract;

import org.telegram.ui.PluginPermissionActivity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Contacts;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ContactSnapshot;
import dev.nextgram.plugin.v1.capabilities.ContactsPage;

public final class PluginContactsImpl implements Contacts {

    interface PermissionRequester {

        CompletableFuture<Boolean> request();
    }

    interface Source {

        ContactsPage load(int offset, int limit) throws PluginFormatException;
    }

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_SCANNED_ROWS = 5000;

    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final PermissionRequester permissionRequester;
    private final Source source;
    private final ExecutorService executor;
    private final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginContactsImpl(
            Context context,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(pluginId, permissions, audit,
                new AndroidPermissionRequester(context.getApplicationContext(), pluginId),
                new AndroidContactSource(context.getApplicationContext()));
    }

    PluginContactsImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            PermissionRequester permissionRequester,
            Source source
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.permissionRequester = permissionRequester;
        this.source = source;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-contacts-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<ContactsPage> list(int offset, int limit) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.CONTACTS_READ)) {
            audit("contacts.list", "E_PERMISSION");
            return failed("E_PERMISSION", "Permission is required: contacts.read");
        }
        int effectiveOffset = Math.max(0, Math.min(offset, MAX_OFFSET));
        int effectiveLimit = limit <= 0 ? DEFAULT_PAGE_SIZE : Math.min(limit, MAX_PAGE_SIZE);
        CompletableFuture<Boolean> granted;
        try {
            granted = permissionRequester.request();
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Contacts permission cannot be requested");
        }
        if (granted == null) {
            return failed("E_UNSUPPORTED", "Contacts permission cannot be requested");
        }
        CompletableFuture<ContactsPage> result = new CompletableFuture<>();
        pending.add(result);
        result.whenComplete((value, error) -> pending.remove(result));
        granted.whenComplete((allowed, error) -> {
            if (error != null) {
                completeFailure(result, "E_UNSUPPORTED",
                        "Contacts permission cannot be requested");
                return;
            }
            if (allowed == null || !allowed) {
                completeFailure(result, "E_PERMISSION",
                        "Android contacts permission was not granted");
                return;
            }
            submit(result, () -> {
                if (closed.get()) {
                    throw new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
                }
                if (!permissions.isGranted(Permissions.CONTACTS_READ)) {
                    throw new PluginFormatException(
                            "E_PERMISSION", "Permission is required: contacts.read");
                }
                ContactsPage page = source.load(effectiveOffset, effectiveLimit);
                audit("contacts.list", "ok");
                return page;
            });
        });
        return result;
    }

    private void submit(CompletableFuture<ContactsPage> result, Operation<ContactsPage> operation) {
        if (closed.get()) {
            completeFailure(result, "E_UNSUPPORTED", "Plugin is unloaded");
            return;
        }
        try {
            executor.execute(() -> {
                if (result.isDone()) {
                    return;
                }
                try {
                    result.complete(operation.run());
                } catch (PluginFormatException error) {
                    audit("contacts.list", error.code());
                    result.completeExceptionally(error);
                } catch (RuntimeException error) {
                    audit("contacts.list", "E_UNSUPPORTED");
                    result.completeExceptionally(new PluginFormatException(
                            "E_UNSUPPORTED", "Contacts are unavailable", error));
                }
            });
        } catch (RejectedExecutionException error) {
            completeFailure(result, "E_UNSUPPORTED", "Plugin is unloaded");
        }
    }

    private void completeFailure(
            CompletableFuture<ContactsPage> result,
            String code,
            String message
    ) {
        if ("E_PERMISSION".equals(code)) {
            audit("contacts.list", code);
        }
        result.completeExceptionally(new PluginFormatException(code, message));
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<?> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    static String normalizePhone(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char symbol = value.charAt(index);
            if (symbol >= '0' && symbol <= '9') {
                result.append(symbol);
            } else if (symbol == '+' && result.length() == 0) {
                result.append('+');
            }
        }
        if (result.length() > 1 && result.charAt(0) == '0' && result.charAt(1) == '0') {
            result.delete(0, 2);
            result.insert(0, '+');
        }
        return result.toString();
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private interface Operation<T> {

        T run() throws PluginFormatException;
    }

    private static final class AndroidPermissionRequester implements PermissionRequester {

        private final Context context;
        private final String pluginId;

        AndroidPermissionRequester(Context context, String pluginId) {
            this.context = context;
            this.pluginId = pluginId;
        }

        @Override
        public CompletableFuture<Boolean> request() {
            if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS)
                    == PackageManager.PERMISSION_GRANTED) {
                return CompletableFuture.completedFuture(true);
            }
            return PluginPermissionActivity.requestContacts(context, pluginId);
        }
    }

    private static final class AndroidContactSource implements Source {

        private final Context context;

        AndroidContactSource(Context context) {
            this.context = context;
        }

        @Override
        public ContactsPage load(int offset, int limit) throws PluginFormatException {
            ContentResolver resolver = context.getContentResolver();
            String[] projection = new String[]{
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
            };
            Map<Long, List<String>> phones = new LinkedHashMap<>();
            Map<Long, String> names = new LinkedHashMap<>();
            int contactIndex = -1;
            long currentId = Long.MIN_VALUE;
            boolean hasMore = false;
            int scanned = 0;
            try (Cursor cursor = resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    null,
                    null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC")) {
                if (cursor == null) {
                    throw new PluginFormatException("E_UNSUPPORTED", "Contacts are unavailable");
                }
                int idIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
                int nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER);
                if (idIndex < 0) {
                    throw new PluginFormatException("E_UNSUPPORTED", "Contacts are unavailable");
                }
                while (cursor.moveToNext()) {
                    if (++scanned > MAX_SCANNED_ROWS) {
                        hasMore = true;
                        break;
                    }
                    long id = cursor.getLong(idIndex);
                    if (id != currentId) {
                        currentId = id;
                        contactIndex++;
                        if (contactIndex >= offset + limit) {
                            hasMore = true;
                            break;
                        }
                    }
                    if (contactIndex < offset) {
                        continue;
                    }
                    List<String> numbers = phones.computeIfAbsent(id, key -> new ArrayList<>());
                    String number = numberIndex >= 0 && !cursor.isNull(numberIndex)
                            ? normalizePhone(cursor.getString(numberIndex))
                            : "";
                    if (!number.isEmpty()) {
                        numbers.add(number);
                    }
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        names.putIfAbsent(id, cursor.getString(nameIndex));
                    }
                }
            } catch (SecurityException error) {
                throw new PluginFormatException(
                        "E_PERMISSION", "Android contacts permission was revoked");
            } catch (RuntimeException error) {
                throw new PluginFormatException("E_UNSUPPORTED", "Contacts are unavailable", error);
            }
            List<ContactSnapshot> contacts = new ArrayList<>();
            for (Map.Entry<Long, List<String>> entry : phones.entrySet()) {
                contacts.add(new ContactSnapshot(
                        entry.getKey(),
                        names.getOrDefault(entry.getKey(), ""),
                        entry.getValue()));
            }
            return new ContactsPage(contacts, offset, hasMore);
        }
    }
}
