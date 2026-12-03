package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

final class AccountActivationGate {

    private final TreeSet<Integer> active = new TreeSet<>();

    synchronized boolean enterActive(int account) {
        return active.add(account);
    }

    synchronized boolean enterInactive(int account) {
        return active.remove(account);
    }

    synchronized List<Integer> activeAccounts() {
        return new ArrayList<>(active);
    }
}
