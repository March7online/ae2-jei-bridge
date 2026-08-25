package com.example.ae2jeibridge.client;

import com.example.ae2jeibridge.core.AeItemStatus;
import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.core.ItemIdentity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Client-side immutable cache used by the JEI renderer. */
public final class ClientSnapshotStore {
    private static final ClientSnapshotStore INSTANCE = new ClientSnapshotStore();

    private final AtomicReference<AeNetworkSnapshot> snapshot = new AtomicReference<>();

    private ClientSnapshotStore() {
    }

    public static ClientSnapshotStore get() {
        return INSTANCE;
    }

    public void replace(AeNetworkSnapshot next) {
        snapshot.set(next);
    }

    public void clear() {
        snapshot.set(null);
    }

    public AeNetworkSnapshot getSnapshot() {
        return snapshot.get();
    }

    public Map<ItemIdentity, AeItemStatus> items() {
        AeNetworkSnapshot current = snapshot.get();
        return current == null ? Map.of() : current.items();
    }

    public boolean accepts(long sequence) {
        AeNetworkSnapshot current = snapshot.get();
        return current == null || sequence > current.sequence();
    }

    public void replaceIfNewer(AeNetworkSnapshot next) {
        snapshot.updateAndGet(current -> current == null || next.sequence() > current.sequence() ? next : current);
    }
}
