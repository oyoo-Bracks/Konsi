package com.lacerna.konsi;

// No need to import Timestamp if it was removed in previous steps and no longer needed here.

public class ClaimDetails {
    private String aidPackId;
    private String aidPackTitle;
    // private String residentId;   // REMOVED
    // private String residentName; // REMOVED
    // private Timestamp claimTimestamp; // Assuming this was already removed as per your previous request
    private int claimedQuantity;

    public ClaimDetails() {
        // Required empty public constructor for Firebase
    }

    // Constructor updated: removed residentId, residentName, and (assuming) claimTimestamp
    public ClaimDetails(String aidPackId, String aidPackTitle, int claimedQuantity) {
        this.aidPackId = aidPackId;
        this.aidPackTitle = aidPackTitle;
        this.claimedQuantity = claimedQuantity;
    }

    // Getters and Setters
    public String getAidPackId() {
        return aidPackId;
    }

    public void setAidPackId(String aidPackId) {
        this.aidPackId = aidPackId;
    }

    public String getAidPackTitle() {
        return aidPackTitle;
    }

    public void setAidPackTitle(String aidPackTitle) { // Corrected setter name from setAidAidPackTitle
        this.aidPackTitle = aidPackTitle;
    }

    // REMOVED: getResidentId()
    // REMOVED: setResidentId()
    // REMOVED: getResidentName()
    // REMOVED: setResidentName()
    // REMOVED: getClaimTimestamp()
    // REMOVED: setClaimTimestamp()

    public int getClaimedQuantity() {
        return claimedQuantity;
    }

    public void setClaimedQuantity(int claimedQuantity) {
        this.claimedQuantity = claimedQuantity;
    }
}