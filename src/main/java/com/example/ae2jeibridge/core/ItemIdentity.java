package com.example.ae2jeibridge.core;

import java.util.Objects;

/** Immutable, serialized identity for an AE item key. */
public record ItemIdentity(String itemId, String normalizedNbt) {
    public ItemIdentity {
        Objects.requireNonNull(itemId, "itemId");
        normalizedNbt = normalizedNbt == null ? "" : normalizedNbt;
    }
}
