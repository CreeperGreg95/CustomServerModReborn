package com.creepergreg.mmcustomservermod.logic;

import com.google.gson.annotations.SerializedName;

public class ImageData {
    @SerializedName("id")
    private int id;

    @SerializedName("filename")
    private String filename;

    @SerializedName("url")
    private String url;

    @SerializedName("author")
    private String author;

    @SerializedName("size_bytes")
    private long sizeBytes;

    @SerializedName("is_private")
    private boolean isPrivate;

    @SerializedName("verified")
    private boolean verified;

    @SerializedName("upload_date")
    private String uploadDate;

    public int getId() { return id; }
    public String getFilename() { return filename; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getAuthor() { return author; }
    public long getSizeBytes() { return sizeBytes; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isVerified() { return verified; }
    public String getUploadDate() { return uploadDate; }

    public boolean canPlayerView(String viewerName) {
        if (!isPrivate) return true;
        if (viewerName == null || author == null) return false;
        return author.equalsIgnoreCase(viewerName);
    }
}