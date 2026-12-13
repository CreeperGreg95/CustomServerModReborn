package com.creepergreg.mmcustomservermod.blockify;

import com.google.gson.annotations.SerializedName;

public class BlockifyTrack {
    public int id;
    public String title;
    public String composer;
    public String uploader;
    public String album;

    @SerializedName(value = "duration_sec", alternate = {"duration", "length", "seconds"})
    public int duration_sec;

    public int plays;
    public String url;
    public boolean is_liked;
    public boolean has_lyrics;
    public boolean is_premium;
    public boolean is_unregistered;
}