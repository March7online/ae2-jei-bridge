package com.example.ae2jeibridge.core;

public record AeItemStatus(long storedAmount, boolean craftable) {
    public AeItemStatus {
        if (storedAmount < 0) {
            throw new IllegalArgumentException("storedAmount must be non-negative");
        }
    }

    public AeItemStatus add(AeItemStatus other) {
        return new AeItemStatus(Math.addExact(storedAmount, other.storedAmount), craftable || other.craftable);
    }
}
