package com.example.ae2jeibridge.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SnapshotAggregator {
    private SnapshotAggregator() {}

    public static AeNetworkSnapshot aggregate(String dimension, long sequence, Iterable<AeNetworkSnapshot> snapshots) {
        Map<ItemIdentity, AeItemStatus> result = new HashMap<>();
        for (AeNetworkSnapshot snapshot : snapshots) {
            if (!dimension.equals(snapshot.dimension())) {
                continue;
            }
            snapshot.items().forEach((identity, status) -> result.merge(identity, status, AeItemStatus::add));
        }
        return new AeNetworkSnapshot(UUID.nameUUIDFromBytes(dimension.getBytes(java.nio.charset.StandardCharsets.UTF_8)), dimension, result, sequence);
    }
}
