package com.example.ae2jeibridge.server;

import com.example.ae2jeibridge.core.AeNetworkSnapshot;

import java.util.UUID;

/** Coordinates registration and refresh without exposing AE2 classes to the core model. */
public final class AeNetworkService {
    private final AeNetworkRegistry registry;
    private final AeNetworkSnapshotReader reader;

    public AeNetworkService(AeNetworkRegistry registry, AeNetworkSnapshotReader reader) {
        this.registry = registry;
        this.reader = reader;
    }

    public boolean discoverAndRefresh(UUID networkId, String dimension, Object grid) {
        try {
            AeNetworkSnapshot snapshot = reader.read(networkId, dimension, grid);
            if (snapshot != null) {
                registry.register(snapshot);
                return true;
            }
        } catch (Exception ignored) {
            // A transiently unavailable grid keeps its last successful snapshot.
        }
        return false;
    }

    public AeNetworkSnapshot aggregate(String dimension) {
        return registry.aggregate(dimension);
    }
}
