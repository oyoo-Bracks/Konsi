package com.lacerna.konsi;

import java.io.Serializable; // <--- ADD THIS IMPORT

public class AidPack implements Serializable { // <--- ADD 'implements Serializable'
    private String id; // Unique ID from Firestore document
    private String aidTitle;
    private String aidType; // e.g., Medical, Financial, School Supplies
    private String aidPackImageUrl;
    private int totalPacks;
    private int claimedPacks;
    private String donorId; // ID of the donor who created this pack

    public AidPack() {
        // Required no-argument constructor for Firestore
    }

    public AidPack(String id, String aidTitle, String aidType, String aidPackImageUrl, int totalPacks, int claimedPacks, String donorId) {
        this.id = id;
        this.aidTitle = aidTitle;
        this.aidType = aidType;
        this.aidPackImageUrl = aidPackImageUrl;
        this.totalPacks = totalPacks;
        this.claimedPacks = claimedPacks;
        this.donorId = donorId;
    }

    // --- Getters ---
    public String getId() {
        return id;
    }

    public String getAidTitle() {
        return aidTitle;
    }

    public String getAidType() {
        return aidType;
    }

    public String getAidPackImageUrl() {
        return aidPackImageUrl;
    }

    public int getTotalPacks() {
        return totalPacks;
    }

    public int getClaimedPacks() {
        return claimedPacks;
    }

    public String getDonorId() {
        return donorId;
    }

    // --- Setters (optional, but good for flexibility if you need to modify object data) ---
    public void setId(String id) {
        this.id = id;
    }

    public void setAidTitle(String aidTitle) {
        this.aidTitle = aidTitle;
    }

    public void setAidType(String aidType) {
        this.aidType = aidType;
    }

    public void setAidPackImageUrl(String aidPackImageUrl) {
        this.aidPackImageUrl = aidPackImageUrl;
    }

    public void setTotalPacks(int totalPacks) {
        this.totalPacks = totalPacks;
    }

    public void setClaimedPacks(int claimedPacks) {
        this.claimedPacks = claimedPacks;
    }

    public void setDonorId(String donorId) {
        this.donorId = donorId;
    }
}