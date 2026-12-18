package com.akilligezi.common;

/** Küresel mesafe hesabı. PostGIS'e geçildiğinde ST_Distance / KNN (<->) bunun yerini alır. */
public final class Geo {

    private static final double EARTH_RADIUS_M = 6_371_000d;

    private Geo() {
    }

    /** İki nokta arası Haversine mesafesi (metre). */
    public static double distanceM(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_M * Math.asin(Math.min(1d, Math.sqrt(a)));
    }
}
