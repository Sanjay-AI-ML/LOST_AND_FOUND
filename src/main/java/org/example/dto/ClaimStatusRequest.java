package org.example.dto;

public class ClaimStatusRequest {
    private String status; // APPROVED or REJECTED

    public ClaimStatusRequest() {}

    public ClaimStatusRequest(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
