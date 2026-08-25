package com.example.ae2jeibridge.server;

import com.example.ae2jeibridge.core.AeItemStatus;
import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.core.ItemIdentity;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AeNetworkServiceTest {
    @Test
    void failedRefreshKeepsLastSuccessfulSnapshot() {
        UUID networkId = UUID.randomUUID();
        ItemIdentity item = new ItemIdentity("minecraft:diamond", "");
        AeNetworkRegistry registry = new AeNetworkRegistry();
        AeNetworkService service = new AeNetworkService(registry, (id, dimension, grid) -> {
            throw new IllegalStateException("grid unavailable");
        });
        registry.register(new AeNetworkSnapshot(networkId, "minecraft:overworld", Map.of(item, new AeItemStatus(8, false)), 1));

        assertFalse(service.discoverAndRefresh(networkId, "minecraft:overworld", null));
        assertEquals(8, service.aggregate("minecraft:overworld").items().get(item).storedAmount());
    }

    @Test
    void successfulRefreshReplacesNetworkSnapshot() {
        UUID networkId = UUID.randomUUID();
        ItemIdentity item = new ItemIdentity("minecraft:diamond", "");
        AeNetworkRegistry registry = new AeNetworkRegistry();
        AeNetworkService service = new AeNetworkService(registry,
                (id, dimension, grid) -> new AeNetworkSnapshot(id, dimension, Map.of(item, new AeItemStatus(12, true)), 2));

        assertTrue(service.discoverAndRefresh(networkId, "minecraft:overworld", null));
        assertEquals(new AeItemStatus(12, true), service.aggregate("minecraft:overworld").items().get(item));
    }
}
