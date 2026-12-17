package com.localsathi.app.service;

import java.util.Calendar;

public class MumbaiTransitEngine {

    public static boolean isMetroName(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.contains("metro") || n.contains("subway") || n.contains("aqua line")
                || n.contains("line 1") || n.contains("line 2") || n.contains("line 3") || n.contains("line 7");
    }

    public static int calculateTrainFare(double d, String serviceName, String trainClass) {
        if (isMetroName(serviceName)) {
            return calculateMetroFare(d);
        }
        int baseSecond = 40;
        if (d <= 10) baseSecond = 5;
        else if (d <= 25) baseSecond = 10;
        else if (d <= 45) baseSecond = 15;
        else if (d <= 65) baseSecond = 20;
        else if (d <= 85) baseSecond = 25;
        else if (d <= 105) baseSecond = 30;
        else if (d <= 125) baseSecond = 35;

        if ("first".equalsIgnoreCase(trainClass)) return Math.max(25, Math.round(baseSecond * 5f));
        if ("ac".equalsIgnoreCase(trainClass)) return Math.max(35, Math.round(baseSecond * 6.5f));
        return baseSecond;
    }

    public static int calculateMetroFare(double d) {
        if (d <= 3) return 10;
        if (d <= 12) return 20;
        if (d <= 18) return 30;
        if (d <= 24) return 40;
        if (d <= 30) return 50;
        if (d <= 36) return 60;
        return 70;
    }

    public static int busFare(double d) {
        if (d <= 5) return 5;
        if (d <= 10) return 10;
        if (d <= 15) return 15;
        if (d <= 20) return 20;
        if (d <= 25) return 25;
        return 30;
    }

    public static int taxiFare(double d, boolean isNight) {
        double fare = d <= 1.5 ? 28.0 : 28.0 + (d - 1.5) * 18.66;
        if (isNight) fare *= 1.25;
        return (int) Math.ceil(fare);
    }

    public static int autoFare(double d, boolean isNight) {
        double fare = d <= 1.5 ? 23.0 : 23.0 + (d - 1.5) * 15.33;
        if (isNight) fare *= 1.25;
        return (int) Math.ceil(fare);
    }

    public static int cabFare(double d) {
        return (int) Math.ceil(80.0 + d * 18.0);
    }

    public static boolean isSouthMumbaiZone(double lat1, double lng1, double lat2, double lng2) {
        return lat1 < 19.045 || lat2 < 19.045;
    }

    public static boolean isPeakRushHour() {
        Calendar cal = Calendar.getInstance();
        double val = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0;
        return (val >= 8.5 && val <= 11.0) || (val >= 17.5 && val <= 20.5);
    }

    public static boolean isDefaultNightFareTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 0 && hour < 5;
    }

    public static String[] detectLineBadge(String serviceName) {
        String s = serviceName != null ? serviceName.toLowerCase() : "";
        if (s.contains("western") || s.contains("wr")) return new String[]{"Western Line", "#2563EB"};
        if (s.contains("central") || s.contains("cr")) return new String[]{"Central Line", "#DC2626"};
        if (s.contains("harbour") || s.contains("hr")) return new String[]{"Harbour Line", "#059669"};
        if (isMetroName(s)) return new String[]{"Mumbai Metro", "#0EA5E9"};
        return new String[]{"Suburban Rail", "#4F46E5"};
    }

    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
