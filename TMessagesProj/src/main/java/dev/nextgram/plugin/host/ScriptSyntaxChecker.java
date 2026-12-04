package dev.nextgram.plugin.host;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Install-time bundle check. The default implementation validates UTF-8 and bracket
 * balance without executing code; the host replaces it with the QuickJS parser when the
 * script runtime is available.
 */
public interface ScriptSyntaxChecker {

    void check(byte[] source) throws PluginFormatException;

    static ScriptSyntaxChecker structural() {
        return source -> {
            if (source == null || source.length == 0) {
                throw new PluginFormatException("E_SCRIPT", "script/main.js is empty");
            }
            String text = decode(source);
            if (text.indexOf('\0') >= 0) {
                throw new PluginFormatException("E_SCRIPT", "script/main.js contains a NUL byte");
            }
            checkBalance(text);
        };
    }

    private static String decode(byte[] source) throws PluginFormatException {
        try {
            CharBuffer decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(source));
            return decoded.toString();
        } catch (CharacterCodingException error) {
            throw new PluginFormatException("E_SCRIPT", "script/main.js is not valid UTF-8", error);
        }
    }

    private static void checkBalance(String text) throws PluginFormatException {
        int round = 0;
        int square = 0;
        int curly = 0;
        char stringQuote = 0;
        boolean lineComment = false;
        boolean blockComment = false;
        boolean escaped = false;
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            char next = index + 1 < text.length() ? text.charAt(index + 1) : 0;
            if (lineComment) {
                if (current == '\n') {
                    lineComment = false;
                }
                continue;
            }
            if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    index++;
                }
                continue;
            }
            if (stringQuote != 0) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == stringQuote) {
                    stringQuote = 0;
                }
                continue;
            }
            if (current == '/' && next == '/') {
                lineComment = true;
                index++;
                continue;
            }
            if (current == '/' && next == '*') {
                blockComment = true;
                index++;
                continue;
            }
            if (current == '"' || current == '\'' || current == '`') {
                stringQuote = current;
                continue;
            }
            if (current == '(') {
                round++;
            } else if (current == ')') {
                round--;
            } else if (current == '[') {
                square++;
            } else if (current == ']') {
                square--;
            } else if (current == '{') {
                curly++;
            } else if (current == '}') {
                curly--;
            }
            if (round < 0 || square < 0 || curly < 0) {
                throw new PluginFormatException("E_SCRIPT", "script/main.js has unbalanced brackets");
            }
        }
        if (stringQuote != 0 || blockComment || round != 0 || square != 0 || curly != 0) {
            throw new PluginFormatException("E_SCRIPT", "script/main.js has unbalanced brackets or strings");
        }
    }
}
