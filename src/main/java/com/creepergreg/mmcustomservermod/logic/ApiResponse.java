package com.creepergreg.mmcustomservermod.logic;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

public class ApiResponse {
    @SerializedName("success")
    private boolean success;

    @SerializedName("count")
    private int count;

    @SerializedName("images")
    private List<ImageData> images;

    public boolean isSuccess() { return success; }
    public int getCount() { return count; }
    public List<ImageData> getImages() { return images != null ? images : Collections.emptyList(); }
}