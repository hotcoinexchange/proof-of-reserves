package com.hotcoin.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotcoin.model.Asset;
import com.hotcoin.model.LeafInput;
import com.hotcoin.model.PublicAnchor;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MerkleBuildSessionTest {
    @Test
    void exportedProofsVerifyAcrossPaddingBoundary() throws Exception {
        List<Asset> assets = List.of(
                new Asset("BTC", 8),
                new Asset("ETH", 7)
        );
        int count = 257;
        Path workDir = Files.createTempDirectory("merkle-test-");

        try (MerkleBuildSession session = MerkleTreeBuilder.open("test-snapshot", assets, workDir)) {
            List<LeafInput> leaves = new ArrayList<>(count);
            for (int index = 0; index < count; index++) {
                String id = String.format("%064x", index + 1);
                String btc = index == 0 ? "1.25" : "0";
                leaves.add(new LeafInput(id, id, Map.of("BTC", btc, "ETH", "0")));
            }

            session.appendBatch(leaves);
            PublicAnchor anchor = session.finish();
            String anchorJson = new ObjectMapper().writeValueAsString(anchor);
            AtomicInteger verified = new AtomicInteger();

            session.exportProofs(64, 4096, batch -> {
                for (var record : batch) {
                    assertTrue(MerkleProofVerifier.verify(record.proofJson(), anchorJson),
                            "invalid proof at index " + record.leafIndex());
                    verified.incrementAndGet();
                }
            });

            assertEquals(count, verified.get());
        } finally {
            try (var paths = Files.walk(workDir)) {
                paths.sorted((left, right) -> right.compareTo(left)).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    @Test
    void singleLeafTreeProducesValidProof() throws Exception {
        List<Asset> assets = List.of(new Asset("USDT", 4));
        Path workDir = Files.createTempDirectory("merkle-single-test-");

        try (MerkleBuildSession session = MerkleTreeBuilder.open("2026-09-21 00:00:00", assets, workDir)) {
            String id = "1".repeat(64);
            session.appendBatch(List.of(new LeafInput(id, id, Map.of("USDT", "100.25"))));
            PublicAnchor anchor = session.finish();
            String anchorJson = new ObjectMapper().writeValueAsString(anchor);
            AtomicInteger verified = new AtomicInteger();

            session.exportProofs(16, 1024, batch -> {
                assertEquals(1, batch.size());
                assertTrue(MerkleProofVerifier.verify(batch.get(0).proofJson(), anchorJson));
                verified.incrementAndGet();
            });

            assertEquals(1, verified.get());
        } finally {
            try (var paths = Files.walk(workDir)) {
                paths.sorted((left, right) -> right.compareTo(left)).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }
}
