package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AccountActivationGateTest {

    @Test
    public void repeatedActivationIsIgnored() {
        AccountActivationGate gate = new AccountActivationGate();

        assertTrue(gate.enterActive(1));
        assertFalse(gate.enterActive(1));
        assertEquals(1, gate.activeAccounts().size());
    }

    @Test
    public void stopRequiresActiveAccount() {
        AccountActivationGate gate = new AccountActivationGate();

        assertFalse(gate.enterInactive(2));
        assertTrue(gate.enterActive(2));
        assertTrue(gate.enterInactive(2));
        assertFalse(gate.enterInactive(2));
        assertTrue(gate.activeAccounts().isEmpty());
    }

    @Test
    public void accountsAreTrackedIndependently() {
        AccountActivationGate gate = new AccountActivationGate();

        assertTrue(gate.enterActive(0));
        assertTrue(gate.enterActive(2));
        assertEquals(2, gate.activeAccounts().size());

        assertTrue(gate.enterInactive(0));
        assertEquals(1, gate.activeAccounts().size());
        assertEquals(2, gate.activeAccounts().get(0).intValue());
    }
}
