package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockchainBlock {
    private int index;
    private long timestamp;
    private String previousHash;
    private String data; // Encoded transaction information (e.g. "CREDENTIAL_HASH: {id, hash}")
    private String hash;
    private long nonce;
}
