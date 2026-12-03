package dev.nextgram.plugin.v1;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;

public interface Accounts {

    List<AccountSnapshot> list();

    int current();
}
