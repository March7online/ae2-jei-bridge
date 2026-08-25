package com.example.ae2jeibridge.core;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record AeNetworkSnapshot(UUID networkId, String dimension, Map<ItemIdentity, AeItemStatus> items, long sequence) {
    public AeNetworkSnapshot {
        Objects.requireNonNull(networkId, "networkId");
        Objects.requireNonNull(dimension, "dimension");
        items = Map.copyOf(items);
    }
}
