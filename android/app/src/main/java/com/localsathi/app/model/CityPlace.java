package com.localsathi.app.model;

public class CityPlace {
    public final String key;
    public final String title;
    public final String description;
    public final int drawableResId;
    public final double lat;
    public final double lng;
    public final String region;
    public final String category;
    public final String bestTime;
    public final String entryFee;
    public final String nearestStation;
    public final String advisory;

    public CityPlace(String key, String title, String description, int drawableResId,
                     double lat, double lng, String region, String category,
                     String bestTime, String entryFee, String nearestStation, String advisory) {
        this.key = key;
        this.title = title;
        this.description = description;
        this.drawableResId = drawableResId;
        this.lat = lat;
        this.lng = lng;
        this.region = region;
        this.category = category;
        this.bestTime = bestTime;
        this.entryFee = entryFee;
        this.nearestStation = nearestStation;
        this.advisory = advisory;
    }
}
