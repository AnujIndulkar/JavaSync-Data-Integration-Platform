
package com.javasync.service;

public record SyncResult(
        int recordsRead,
        int recordsWritten
) {
}
