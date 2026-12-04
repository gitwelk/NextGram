package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.net.InetAddress;

public class HttpPolicyTest {

    @Test
    public void rejectsPlainHttp() {
        assertRejected("E_INVALID_ARGUMENT", "http://example.com/path");
    }

    @Test
    public void rejectsNonHttpSchemes() {
        assertRejected("E_INVALID_ARGUMENT", "file:///data/local/tmp/secret");
        assertRejected("E_INVALID_ARGUMENT", "ftp://example.com/file");
    }

    @Test
    public void rejectsUserInfo() {
        assertRejected("E_INVALID_ARGUMENT", "https://user:pass@example.com/");
    }

    @Test
    public void rejectsLocalAndPrivateAddresses() {
        assertFalse(HttpPolicy.isPublic(address("127.0.0.1")));
        assertFalse(HttpPolicy.isPublic(address("10.1.2.3")));
        assertFalse(HttpPolicy.isPublic(address("172.16.0.1")));
        assertFalse(HttpPolicy.isPublic(address("172.31.255.255")));
        assertFalse(HttpPolicy.isPublic(address("192.168.1.1")));
        assertFalse(HttpPolicy.isPublic(address("169.254.1.1")));
        assertFalse(HttpPolicy.isPublic(address("100.64.0.1")));
        assertFalse(HttpPolicy.isPublic(address("0.0.0.0")));
        assertFalse(HttpPolicy.isPublic(address("::1")));
        assertFalse(HttpPolicy.isPublic(address("fc00::1")));
        assertFalse(HttpPolicy.isPublic(address("fe80::1")));
    }

    @Test
    public void acceptsPublicAddresses() {
        assertTrue(HttpPolicy.isPublic(address("1.1.1.1")));
        assertTrue(HttpPolicy.isPublic(address("8.8.8.8")));
        assertTrue(HttpPolicy.isPublic(address("2606:4700:4700::1111")));
    }

    @Test
    public void validatesHttpsUrl() throws Exception {
        assertTrue(HttpPolicy.validateUrl("https://example.com/api").getHost().equals("example.com"));
    }

    @Test
    public void rejectsOversizedResponse() {
        try {
            HttpPolicy.validateResponseSize(HttpPolicy.MAX_RESPONSE_BYTES + 1);
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertTrue("E_NETWORK_POLICY".equals(exception.code()));
        }
    }

    private static InetAddress address(String value) {
        try {
            return InetAddress.getByName(value);
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    private static void assertRejected(String code, String url) {
        try {
            HttpPolicy.validateUrl(url);
            fail("Expected PluginFormatException for " + url);
        } catch (PluginFormatException exception) {
            assertTrue(code.equals(exception.code()));
        }
    }
}
