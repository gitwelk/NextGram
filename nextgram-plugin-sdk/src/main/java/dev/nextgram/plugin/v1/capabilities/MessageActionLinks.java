/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class MessageActionLinks {

    public static final String SCHEME = "nextgram";
    public static final String AUTHORITY = "action";
    public static final int MAX_ACTIONS = 4;
    public static final int MAX_LABEL_LENGTH = 64;
    public static final int MAX_DATA_LENGTH = 512;
    public static final int MAX_URL_LENGTH = 2_048;
    public static final String SEPARATOR = " \u00b7 ";

    private static final String SCHEME_PREFIX = SCHEME + "://" + AUTHORITY + "/";
    private static final Pattern ID_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,127}");
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private MessageActionLinks() {
    }

    public static String buildUrl(String pluginId, String actionId, String data) {
        String idError = idError(pluginId);
        if (idError != null) {
            throw new IllegalArgumentException(idError);
        }
        idError = idError(actionId);
        if (idError != null) {
            throw new IllegalArgumentException(idError);
        }
        String value = data != null ? data : "";
        if (value.length() > MAX_DATA_LENGTH) {
            throw new IllegalArgumentException("action data is too long");
        }
        StringBuilder url = new StringBuilder(SCHEME_PREFIX);
        encodeComponent(pluginId, url);
        url.append('/');
        encodeComponent(actionId, url);
        if (!value.isEmpty()) {
            url.append("?data=");
            encodeComponent(value, url);
        }
        if (url.length() > MAX_URL_LENGTH) {
            throw new IllegalArgumentException("action url is too long");
        }
        return url.toString();
    }

    public static Ref parse(String url) {
        if (url == null || url.length() > MAX_URL_LENGTH || !isActionUrl(url)) {
            return null;
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException error) {
            return null;
        }
        if (!SCHEME.equalsIgnoreCase(uri.getScheme())
                || !AUTHORITY.equalsIgnoreCase(uri.getHost())
                || uri.getUserInfo() != null
                || uri.getPort() != -1
                || uri.getFragment() != null) {
            return null;
        }
        String path = uri.getRawPath();
        if (path == null || !path.startsWith("/")) {
            return null;
        }
        String[] segments = path.substring(1).split("/", -1);
        if (segments.length != 2) {
            return null;
        }
        String pluginId = decodeComponent(segments[0]);
        String actionId = decodeComponent(segments[1]);
        if (pluginId == null || actionId == null
                || idError(pluginId) != null || idError(actionId) != null) {
            return null;
        }
        String data = "";
        String query = uri.getRawQuery();
        if (query != null) {
            if (!query.startsWith("data=") || query.indexOf('&') >= 0) {
                return null;
            }
            data = decodeComponent(query.substring(5));
            if (data == null || data.length() > MAX_DATA_LENGTH) {
                return null;
            }
        }
        return new Ref(pluginId, actionId, data);
    }

    public static boolean isActionUrl(String url) {
        return url != null && url.regionMatches(true, 0, SCHEME + ":", 0, SCHEME.length() + 1);
    }

    public static String idError(String id) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            return "id must match [A-Za-z0-9][A-Za-z0-9._-]{0,127}";
        }
        return null;
    }

    public static Row row(String pluginId, List<MessageActionLink> links) {
        if (links == null || links.isEmpty()) {
            throw new IllegalArgumentException("at least one action is required");
        }
        if (links.size() > MAX_ACTIONS) {
            throw new IllegalArgumentException("no more than " + MAX_ACTIONS + " actions are allowed");
        }
        if (idError(pluginId) != null) {
            throw new IllegalArgumentException("plugin id is invalid");
        }
        StringBuilder text = new StringBuilder();
        List<MessageEntity> entities = new ArrayList<>(links.size());
        for (int index = 0; index < links.size(); index++) {
            MessageActionLink link = links.get(index);
            if (link == null) {
                throw new IllegalArgumentException("action must not be null");
            }
            String label = link.label();
            if (label.isEmpty() || label.length() > MAX_LABEL_LENGTH || hasControlCharacter(label)) {
                throw new IllegalArgumentException(
                        "action label length must be 1.." + MAX_LABEL_LENGTH + " without control characters");
            }
            if (index > 0) {
                text.append(SEPARATOR);
            }
            int offset = text.length();
            text.append(label);
            String url = buildUrl(pluginId, link.actionId(), link.data());
            entities.add(new MessageEntity(
                    MessageEntity.Type.TEXT_URL, offset, label.length(), url));
        }
        if (text.length() > 4096) {
            throw new IllegalArgumentException("action row is too long");
        }
        return new Row(text.toString(), Collections.unmodifiableList(entities));
    }

    public static SendTextRequest.Builder appendRow(
            SendTextRequest.Builder builder, String pluginId, List<MessageActionLink> links) {
        Row row = row(pluginId, links);
        builder.text(row.text());
        builder.entities(row.entities());
        return builder;
    }

    private static boolean hasControlCharacter(String value) {
        for (int index = 0; index < value.length(); index++) {
            if (Character.isISOControl(value.charAt(index))) {
                return true;
            }
        }
        return false;
    }

    private static void encodeComponent(String value, StringBuilder output) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        for (byte valueByte : bytes) {
            int unsigned = valueByte & 0xFF;
            if (isUnreserved(unsigned)) {
                output.append((char) unsigned);
            } else {
                output.append('%');
                output.append(HEX[unsigned >> 4]);
                output.append(HEX[unsigned & 0x0F]);
            }
        }
    }

    private static String decodeComponent(String value) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '%') {
                if (index + 2 >= value.length()) {
                    return null;
                }
                int high = Character.digit(value.charAt(index + 1), 16);
                int low = Character.digit(value.charAt(index + 2), 16);
                if (high < 0 || low < 0) {
                    return null;
                }
                bytes.write((high << 4) | low);
                index += 2;
            } else {
                int codePoint = value.codePointAt(index);
                byte[] encoded = new String(Character.toChars(codePoint))
                        .getBytes(StandardCharsets.UTF_8);
                bytes.write(encoded, 0, encoded.length);
                index += Character.charCount(codePoint) - 1;
            }
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes.toByteArray()))
                    .toString();
        } catch (CharacterCodingException error) {
            return null;
        }
    }

    private static boolean isUnreserved(int value) {
        return value >= 'A' && value <= 'Z'
                || value >= 'a' && value <= 'z'
                || value >= '0' && value <= '9'
                || value == '-' || value == '.' || value == '_' || value == '~';
    }

    public static final class Ref {

        private final String pluginId;
        private final String actionId;
        private final String data;

        private Ref(String pluginId, String actionId, String data) {
            this.pluginId = pluginId;
            this.actionId = actionId;
            this.data = data;
        }

        public String pluginId() {
            return pluginId;
        }

        public String actionId() {
            return actionId;
        }

        public String data() {
            return data;
        }
    }

    public static final class Row {

        private final String text;
        private final List<MessageEntity> entities;

        private Row(String text, List<MessageEntity> entities) {
            this.text = text;
            this.entities = entities;
        }

        public String text() {
            return text;
        }

        public List<MessageEntity> entities() {
            return entities;
        }
    }
}
