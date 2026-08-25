package com.example.ae2jeibridge.server;

import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.core.SnapshotAggregator;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-owned registry; adapters are responsible for discovering and reading grids. */
public final class AeNetworkRegistry {
    private final Map<UUID, AeNetworkSnapshot> networks = new HashMap<>();
    private long sequence;

    public void register(AeNetworkSnapshot snapshot) {
        networks.put(snapshot.networkId(), snapshot);
    }

    public void remove(UUID networkId) {
        networks.remove(networkId);
    }

    public AeNetworkSnapshot aggregate(String dimension) {
        return SnapshotAggregator.aggregate(dimension, ++sequence, networks.values());
    }

    public int size() {
        return networks.size();
    }

    public void clear() {
        networks.clear();
    }
}
