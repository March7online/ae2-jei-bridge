package com.example.ae2jeibridge.server;

import com.example.ae2jeibridge.core.AeNetworkSnapshot;

import java.util.UUID;

/**
 * Reads one network snapshot from an opaque grid handle. The handle is typed
 * as Object so unit tests and the core model never depend on AE2 classes.
 */
@FunctionalInterface
public interface AeNetworkSnapshotReader {
    AeNetworkSnapshot read(UUID networkId, String dimension, Object grid) throws Exception;
}
