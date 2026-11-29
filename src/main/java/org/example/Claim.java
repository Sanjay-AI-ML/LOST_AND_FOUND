
package org.example;

public class Claim {

    private int itemId;
    private int userId;
    private String claimReason;

    public Claim(int itemId, int userId, String claimReason) {
        this.itemId = itemId;
        this.userId = userId;
        this.claimReason = claimReason;
    }

    public int getItemId() {
        return itemId;
    }

    public int getUserId() {
        return userId;
    }

    public String getClaimReason() {
        return claimReason;
    }
}
