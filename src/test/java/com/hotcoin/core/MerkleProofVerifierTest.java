package com.hotcoin.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MerkleProofVerifierTest {
    @Test
    void sampleProofIsValid() throws Exception {
        String proof = Files.readString(Path.of("examples/sample-proof.json"));
        String anchor = Files.readString(Path.of("examples/sample-anchor.json"));

        assertTrue(MerkleProofVerifier.verify(proof, anchor));
    }

    @Test
    void tamperedProofIsRejected() throws Exception {
        String proof = Files.readString(Path.of("examples/sample-proof.json"));
        String anchor = Files.readString(Path.of("examples/sample-anchor.json"));
        String tampered = proof.replace("1873.62448192", "1873.62448193");

        assertFalse(MerkleProofVerifier.verify(tampered, anchor));
    }

    @Test
    void malformedJsonIsRejected() {
        assertFalse(MerkleProofVerifier.verify("{", "{}"));
        assertFalse(MerkleProofVerifier.verify(null, "{}"));
    }
}
