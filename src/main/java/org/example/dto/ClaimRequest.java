package org.example.dto;

public class ClaimRequest {
    private int itemId;
    private String claimReason;

    public ClaimRequest() {}

    public ClaimRequest(int itemId, String claimReason) {
        this.itemId = itemId;
        this.claimReason = claimReason;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getClaimReason() {
        return claimReason;
    }

    public void setClaimReason(String claimReason) {
        this.claimReason = claimReason;
    }
}
