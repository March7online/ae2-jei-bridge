package com.example.ae2jeibridge.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotAggregatorTest {
    private static final ItemIdentity IRON = new ItemIdentity("minecraft:iron_ingot", "");

    @Test
    void sumsItemsAndPreservesCraftableAcrossNetworks() {
        var first = new AeNetworkSnapshot(UUID.randomUUID(), "minecraft:overworld", Map.of(IRON, new AeItemStatus(32, false)), 1);
        var second = new AeNetworkSnapshot(UUID.randomUUID(), "minecraft:overworld", Map.of(IRON, new AeItemStatus(64, true)), 1);

        var result = SnapshotAggregator.aggregate("minecraft:overworld", 2, List.of(first, second));

        assertEquals(new AeItemStatus(96, true), result.items().get(IRON));
    }

    @Test
    void ignoresOtherDimensions() {
        var overworld = new AeNetworkSnapshot(UUID.randomUUID(), "minecraft:overworld", Map.of(IRON, new AeItemStatus(32, false)), 1);
        var nether = new AeNetworkSnapshot(UUID.randomUUID(), "minecraft:the_nether", Map.of(IRON, new AeItemStatus(64, false)), 1);

        var result = SnapshotAggregator.aggregate("minecraft:overworld", 2, List.of(overworld, nether));

        assertEquals(32, result.items().get(IRON).storedAmount());
        assertTrue(result.items().containsKey(IRON));
    }
}
