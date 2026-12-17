package com.localsathi.app.service;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;

import com.localsathi.app.BuildConfig;
import com.localsathi.app.data.MumbaiPlacesData;
import com.localsathi.app.model.CityPlace;
import com.localsathi.app.model.NearbyPlace;
import com.localsathi.app.model.TransitRouteInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GoogleMapsRestClient {

    private static final ExecutorService EXEC = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface WeatherCallback {
        void onResult(int tempC, String conditionLabel);
    }

    public interface NearbyCallback {
        void onResult(List<NearbyPlace> places, boolean fromOfflineFallback);
    }

    public interface GeocodeCallback {
        void onResult(double lat, double lng, String resolvedName, boolean found);
    }

    public interface DirectionsCallback {
        void onResult(double distanceKm, int durationMins, List<TransitRouteInfo> transitRoutes, String mainPolyline, String note);
    }

    public interface ChatCallback {
        void onReply(String reply);
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(9000);
        conn.setReadTimeout(9000);
        int code = conn.getResponseCode();
        BufferedReader br = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream(),
                StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        conn.disconnect();
        return sb.toString();
    }

    public static void fetchMumbaiWeather(WeatherCallback cb) {
        EXEC.execute(() -> {
            int temp = 29;
            String label = "Coastal Breeze";
            try {
                String json = httpGet("https://api.open-meteo.com/v1/forecast?latitude=19.076&longitude=72.8777&current=temperature_2m,weather_code");
                JSONObject obj = new JSONObject(json);
                JSONObject cur = obj.optJSONObject("current");
                if (cur != null) {
                    temp = (int) Math.round(cur.optDouble("temperature_2m", 29));
                    int code = cur.optInt("weather_code", 0);
                    if (code >= 51 && code <= 67) label = "Light Rain";
                    else if (code >= 80) label = "Monsoon Showers";
                    else if (code >= 1 && code <= 3) label = "Partly Cloudy";
                    else label = "Clear Skies";
                }
            } catch (Exception ignored) {
            }
            int fTemp = temp;
            String fLabel = label;
            MAIN.post(() -> cb.onResult(fTemp, fLabel));
        });
    }

    public static void fetchNearbyPlaces(double userLat, double userLng, int radiusKm, String keyword, NearbyCallback cb) {
        EXEC.execute(() -> {
            List<NearbyPlace> out = new ArrayList<>();
            boolean offlineFallback = false;

            try {
                String key = BuildConfig.MAPS_API_KEY;
                if (key != null && !key.isEmpty()) {
                    String q = URLEncoder.encode(keyword, "UTF-8");
                    String url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json?location="
                            + userLat + "," + userLng + "&radius=" + (radiusKm * 1000)
                            + "&keyword=" + q + "&key=" + URLEncoder.encode(key, "UTF-8");
                    String body = httpGet(url);
                    JSONObject root = new JSONObject(body);
                    if ("OK".equals(root.optString("status"))) {
                        JSONArray arr = root.optJSONArray("results");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject p = arr.getJSONObject(i);
                                JSONObject geom = p.optJSONObject("geometry");
                                JSONObject loc = geom != null ? geom.optJSONObject("location") : null;
                                if (loc == null) continue;

                                double lat = loc.getDouble("lat");
                                double lng = loc.getDouble("lng");
                                double dist = MumbaiTransitEngine.haversineKm(userLat, userLng, lat, lng);
                                if (dist > radiusKm) continue;

                                NearbyPlace np = new NearbyPlace();
                                np.name = p.optString("name", "Place");
                                np.address = p.optString("vicinity", "");
                                np.placeId = p.optString("place_id", np.name);
                                np.lat = lat;
                                np.lng = lng;
                                np.distanceKm = Math.round(dist * 100.0) / 100.0;
                                np.walkMins = Math.max(1, (int) Math.round((dist / 4.8) * 60.0));
                                np.rating = p.optDouble("rating", 0.0);
                                np.ratingCount = p.optInt("user_ratings_total", 0);
                                JSONObject oh = p.optJSONObject("opening_hours");
                                if (oh != null && oh.has("open_now")) {
                                    np.isOpen = oh.getBoolean("open_now");
                                }
                                JSONArray photos = p.optJSONArray("photos");
                                if (photos != null && photos.length() > 0) {
                                    np.photoReference = photos.getJSONObject(0).optString("photo_reference", null);
                                }
                                out.add(np);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            // Graceful offline/local Mumbai fallback if API returns empty or key is Android-restricted
            if (out.isEmpty()) {
                offlineFallback = true;
                String low = keyword != null ? keyword.toLowerCase(Locale.ROOT) : "";
                for (CityPlace cp : MumbaiPlacesData.getAllPlaces()) {
                    double dist = MumbaiTransitEngine.haversineKm(userLat, userLng, cp.lat, cp.lng);
                    if (!low.isEmpty()) {
                        boolean match = cp.title.toLowerCase(Locale.ROOT).contains(low)
                                || cp.category.toLowerCase(Locale.ROOT).contains(low)
                                || cp.nearestStation.toLowerCase(Locale.ROOT).contains(low)
                                || (low.contains("station") || low.contains("transport") || low.contains("bus"));
                        if (!match && dist > radiusKm) continue;
                    }
                    NearbyPlace np = new NearbyPlace();
                    np.name = cp.title;
                    np.address = cp.region + " Mumbai · Near " + cp.nearestStation;
                    np.placeId = cp.key;
                    np.lat = cp.lat;
                    np.lng = cp.lng;
                    np.distanceKm = Math.round(dist * 100.0) / 100.0;
                    np.walkMins = Math.max(1, (int) Math.round((dist / 4.8) * 60.0));
                    np.rating = 4.6;
                    np.ratingCount = 120;
                    np.isOpen = true;
                    out.add(np);
                }
            }

            Collections.sort(out, Comparator.comparingDouble(a -> a.distanceKm));
            if (out.size() > 15) out = new ArrayList<>(out.subList(0, 15));
            List<NearbyPlace> finalOut = out;
            boolean finalFallback = offlineFallback;
            MAIN.post(() -> cb.onResult(finalOut, finalFallback));
        });
    }

    public static String buildPhotoUrl(String photoReference) {
        if (photoReference == null || photoReference.isEmpty() || BuildConfig.MAPS_API_KEY.isEmpty()) return null;
        try {
            return "https://maps.googleapis.com/maps/api/place/photo?maxwidth=300&photo_reference="
                    + URLEncoder.encode(photoReference, "UTF-8")
                    + "&key=" + URLEncoder.encode(BuildConfig.MAPS_API_KEY, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static void resolvePlaceLatLng(Context ctx, String rawText, GeocodeCallback cb) {
        EXEC.execute(() -> {
            String query = rawText != null ? rawText.trim() : "";
            if (query.isEmpty()) {
                MAIN.post(() -> cb.onResult(0, 0, "", false));
                return;
            }

            // 1. Check built-in Mumbai landmarks first (instant & offline-safe)
            String low = query.toLowerCase(Locale.ROOT);
            for (CityPlace cp : MumbaiPlacesData.getAllPlaces()) {
                if (cp.title.toLowerCase(Locale.ROOT).contains(low) || low.contains(cp.title.toLowerCase(Locale.ROOT))) {
                    MAIN.post(() -> cb.onResult(cp.lat, cp.lng, cp.title, true));
                    return;
                }
            }

            // 2. Try Android built-in Geocoder
            try {
                Geocoder geocoder = new Geocoder(ctx, Locale.getDefault());
                String scoped = low.contains("mumbai") ? query : query + ", Mumbai, Maharashtra, India";
                List<Address> addresses = geocoder.getFromLocationName(scoped, 1, 18.85, 72.75, 19.35, 73.05);
                if (addresses == null || addresses.isEmpty()) {
                    addresses = geocoder.getFromLocationName(query, 1);
                }
                if (addresses != null && !addresses.isEmpty()) {
                    Address a = addresses.get(0);
                    MAIN.post(() -> cb.onResult(a.getLatitude(), a.getLongitude(), query, true));
                    return;
                }
            } catch (Exception ignored) {
            }

            // 3. Fallback: Google Places FindPlaceFromText REST API
            try {
                String key = BuildConfig.MAPS_API_KEY;
                if (!key.isEmpty()) {
                    String scoped = low.contains("mumbai") ? query : query + ", Mumbai";
                    String url = "https://maps.googleapis.com/maps/api/place/findplacefromtext/json?input="
                            + URLEncoder.encode(scoped, "UTF-8")
                            + "&inputtype=textquery&fields=geometry,name&key="
                            + URLEncoder.encode(key, "UTF-8");
                    JSONObject root = new JSONObject(httpGet(url));
                    JSONArray cand = root.optJSONArray("candidates");
                    if (cand != null && cand.length() > 0) {
                        JSONObject c0 = cand.getJSONObject(0);
                        JSONObject loc = c0.getJSONObject("geometry").getJSONObject("location");
                        double lat = loc.getDouble("lat");
                        double lng = loc.getDouble("lng");
                        String name = c0.optString("name", query);
                        MAIN.post(() -> cb.onResult(lat, lng, name, true));
                        return;
                    }
                }
            } catch (Exception ignored) {
            }

            // 4. Fallback: OpenStreetMap Nominatim geocoding scoped to Mumbai
            try {
                String scoped = low.contains("mumbai") ? query : query + ", Mumbai, India";
                String nomUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q="
                        + URLEncoder.encode(scoped, "UTF-8");
                HttpURLConnection conn = (HttpURLConnection) new URL(nomUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "LocalSathiAndroid/1.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String ln;
                    while ((ln = br.readLine()) != null) sb.append(ln);
                    br.close();
                    JSONArray arr = new JSONArray(sb.toString());
                    if (arr.length() > 0) {
                        JSONObject o = arr.getJSONObject(0);
                        double lat = Double.parseDouble(o.getString("lat"));
                        double lng = Double.parseDouble(o.getString("lon"));
                        conn.disconnect();
                        MAIN.post(() -> cb.onResult(lat, lng, query, true));
                        return;
                    }
                }
                conn.disconnect();
            } catch (Exception ignored) {
            }

            MAIN.post(() -> cb.onResult(0, 0, query, false));
        });
    }

    public static void fetchDirections(double fromLat, double fromLng, double toLat, double toLng,
                                       String mode, String trainClass, DirectionsCallback cb) {
        EXEC.execute(() -> {
            double haversineDist = MumbaiTransitEngine.haversineKm(fromLat, fromLng, toLat, toLng);
            List<TransitRouteInfo> transitRoutes = new ArrayList<>();
            double finalDist = haversineDist;
            int finalDuration = Math.max(5, (int) Math.round((haversineDist / 25.0) * 60.0));
            String polyline = "";
            String note = "";

            try {
                String key = BuildConfig.MAPS_API_KEY;
                if (!key.isEmpty()) {
                    String apiMode = "driving";
                    String transitParam = "";
                    if ("Train".equals(mode)) {
                        apiMode = "transit";
                        // Strictly prefer Suburban Rail / Train first (excluding subway)
                        transitParam = "&transit_mode=train|rail&transit_routing_preference=fewer_transfers&alternatives=true";
                    } else if ("Metro".equals(mode)) {
                        apiMode = "transit";
                        transitParam = "&transit_mode=subway&transit_routing_preference=fewer_transfers&alternatives=true";
                    } else if ("Bus".equals(mode)) {
                        apiMode = "transit";
                        transitParam = "&transit_mode=bus&alternatives=true";
                    } else if ("Walk".equals(mode)) {
                        apiMode = "walking";
                    }

                    String baseUrl = "https://maps.googleapis.com/maps/api/directions/json?origin="
                            + fromLat + "," + fromLng + "&destination=" + toLat + "," + toLng
                            + "&mode=" + apiMode + transitParam + "&key=" + URLEncoder.encode(key, "UTF-8");

                    JSONObject root = new JSONObject(httpGet(baseUrl));
                    String status = root.optString("status");

                    if (!"OK".equals(status) && "Train".equals(mode)) {
                        note = "No direct Suburban Rail found; showing Metro/Transit fallback.";
                        String fbUrl = "https://maps.googleapis.com/maps/api/directions/json?origin="
                                + fromLat + "," + fromLng + "&destination=" + toLat + "," + toLng
                                + "&mode=transit&alternatives=true&key=" + URLEncoder.encode(key, "UTF-8");
                        root = new JSONObject(httpGet(fbUrl));
                        status = root.optString("status");
                    }

                    if ("OK".equals(status)) {
                        JSONArray routes = root.optJSONArray("routes");
                        if (routes != null && routes.length() > 0) {
                            if ("Train".equals(mode) || "Metro".equals(mode)) {
                                Set<String> seen = new HashSet<>();
                                for (int i = 0; i < routes.length(); i++) {
                                    JSONObject r = routes.getJSONObject(i);
                                    JSONObject leg = r.getJSONArray("legs").getJSONObject(0);
                                    JSONArray steps = leg.getJSONArray("steps");
                                    double railDist = 0;
                                    boolean hasMetro = false;
                                    boolean hasLocal = false;
                                    List<String> names = new ArrayList<>();
                                    List<String> instr = new ArrayList<>();

                                    for (int s = 0; s < steps.length(); s++) {
                                        JSONObject st = steps.getJSONObject(s);
                                        String tMode = st.optString("travel_mode");
                                        if ("TRANSIT".equals(tMode) && st.has("transit_details")) {
                                            JSONObject td = st.getJSONObject("transit_details");
                                            JSONObject line = td.optJSONObject("line");
                                            String vType = line != null && line.has("vehicle")
                                                    ? line.getJSONObject("vehicle").optString("type", "") : "";
                                            String sName = line != null
                                                    ? (line.has("short_name") ? line.optString("short_name") : line.optString("name", "Transit"))
                                                    : "Transit";
                                            String dep = td.getJSONObject("departure_stop").optString("name");
                                            String arr = td.getJSONObject("arrival_stop").optString("name");
                                            double stDist = st.getJSONObject("distance").getDouble("value") / 1000.0;

                                            if ("HEAVY_RAIL".equals(vType) || "SUBWAY".equals(vType) || "COMMUTER_TRAIN".equals(vType)
                                                    || "RAIL".equals(vType) || sName.toLowerCase().contains("train")
                                                    || sName.toLowerCase().contains("metro") || sName.toLowerCase().contains("line")) {
                                                railDist += stDist;
                                                if (!names.contains(sName)) names.add(sName);
                                                if ("SUBWAY".equals(vType) || MumbaiTransitEngine.isMetroName(sName)) {
                                                    hasMetro = true;
                                                    instr.add("🚇 Board " + sName + " from " + dep + " to " + arr);
                                                } else {
                                                    hasLocal = true;
                                                    instr.add("🚆 Board " + sName + " from " + dep + " to " + arr);
                                                }
                                            } else {
                                                instr.add("🚌 Take " + sName + " from " + dep);
                                            }
                                        } else if ("WALKING".equals(tMode)) {
                                            String html = st.optString("html_instructions", "").replaceAll("<[^>]*>", "");
                                            if (!html.isEmpty()) instr.add("🚶 " + html);
                                        }
                                    }

                                    if (names.isEmpty()) continue;
                                    String svcStr = String.join(" + ", names);
                                    double totDist = leg.getJSONObject("distance").getDouble("value") / 1000.0;
                                    int mins = Math.max(1, (int) Math.round(leg.getJSONObject("duration").getDouble("value") / 60.0));
                                    String rk = svcStr + "-" + mins;
                                    if (!seen.add(rk)) continue;

                                    TransitRouteInfo info = new TransitRouteInfo();
                                    info.routeIndex = i;
                                    info.serviceName = svcStr;
                                    info.distanceKm = totDist;
                                    info.trainDistKm = railDist > 0 ? railDist : totDist;
                                    info.timeMins = mins;
                                    info.costInr = "Metro".equals(mode)
                                            ? MumbaiTransitEngine.calculateMetroFare(info.trainDistKm)
                                            : MumbaiTransitEngine.calculateTrainFare(info.trainDistKm, svcStr, trainClass);
                                    info.instructions = String.join(" ➔ ", instr);
                                    info.isMetro = hasMetro && !hasLocal;
                                    info.hasLocalTrain = hasLocal;
                                    String[] badge = MumbaiTransitEngine.detectLineBadge(svcStr);
                                    info.lineLabel = badge[0];
                                    info.lineColorHex = badge[1];
                                    JSONObject ov = r.optJSONObject("overview_polyline");
                                    info.encodedPolyline = ov != null ? ov.optString("points", "") : "";
                                    transitRoutes.add(info);
                                }

                                if ("Train".equals(mode)) {
                                    Collections.sort(transitRoutes, (a, b) -> Boolean.compare(b.hasLocalTrain, a.hasLocalTrain));
                                }

                                if (!transitRoutes.isEmpty()) {
                                    finalDist = transitRoutes.get(0).distanceKm;
                                    finalDuration = transitRoutes.get(0).timeMins;
                                    polyline = transitRoutes.get(0).encodedPolyline;
                                } else {
                                    JSONObject leg0 = routes.getJSONObject(0).getJSONArray("legs").getJSONObject(0);
                                    finalDist = leg0.getJSONObject("distance").getDouble("value") / 1000.0;
                                    finalDuration = Math.max(1, (int) Math.round(leg0.getJSONObject("duration").getDouble("value") / 60.0));
                                    JSONObject ov = routes.getJSONObject(0).optJSONObject("overview_polyline");
                                    polyline = ov != null ? ov.optString("points", "") : "";
                                }
                            } else {
                                JSONObject r0 = routes.getJSONObject(0);
                                JSONObject leg0 = r0.getJSONArray("legs").getJSONObject(0);
                                finalDist = leg0.getJSONObject("distance").getDouble("value") / 1000.0;
                                finalDuration = Math.max(1, (int) Math.round(leg0.getJSONObject("duration").getDouble("value") / 60.0));
                                JSONObject ov = r0.optJSONObject("overview_polyline");
                                polyline = ov != null ? ov.optString("points", "") : "";
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            // OSRM free routing fallback for road/walk/cab polylines if Google Directions returned empty/denied
            if (polyline.isEmpty()) {
                try {
                    String osrmProfile = "Walk".equals(mode) ? "foot" : "driving";
                    String osrmUrl = "https://router.project-osrm.org/route/v1/" + osrmProfile + "/"
                            + fromLng + "," + fromLat + ";" + toLng + "," + toLat
                            + "?overview=full&geometries=polyline";
                    JSONObject osrm = new JSONObject(httpGet(osrmUrl));
                    JSONArray oRoutes = osrm.optJSONArray("routes");
                    if (oRoutes != null && oRoutes.length() > 0) {
                        JSONObject r0 = oRoutes.getJSONObject(0);
                        double osrmDist = r0.optDouble("distance", haversineDist * 1000.0) / 1000.0;
                        int osrmMins = Math.max(2, (int) Math.round(r0.optDouble("duration", finalDuration * 60.0) / 60.0));
                        polyline = r0.optString("geometry", "");
                        finalDist = Math.round(osrmDist * 100.0) / 100.0;
                        if ("Train".equals(mode)) {
                            finalDuration = Math.max(5, (int) Math.round((finalDist / 38.0) * 60.0) + 6);
                        } else if ("Metro".equals(mode)) {
                            finalDuration = Math.max(4, (int) Math.round((finalDist / 34.0) * 60.0) + 5);
                        } else if ("Bus".equals(mode)) {
                            finalDuration = (int) Math.round(osrmMins * 1.35);
                        } else {
                            finalDuration = osrmMins;
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            if (("Train".equals(mode) || "Metro".equals(mode)) && transitRoutes.isEmpty()) {
                TransitRouteInfo fb = new TransitRouteInfo();
                fb.routeIndex = 0;
                fb.isMetro = "Metro".equals(mode);
                fb.hasLocalTrain = !fb.isMetro;
                fb.distanceKm = finalDist;
                fb.trainDistKm = finalDist;
                fb.timeMins = fb.isMetro
                        ? Math.max(5, (int) Math.round((finalDist / 34.0) * 60.0) + 4)
                        : Math.max(6, (int) Math.round((finalDist / 38.0) * 60.0) + 5);
                fb.serviceName = fb.isMetro ? "Mumbai Metro Corridor" : "Mumbai Suburban Local Rail";
                fb.lineLabel = fb.isMetro ? "Metro Line" : (fromLng < 72.845 ? "WR · Western Line" : "CR · Central/Harbour");
                fb.lineColorHex = fb.isMetro ? "#22C55E" : "#38BDF8";
                fb.costInr = fb.isMetro
                        ? MumbaiTransitEngine.calculateMetroFare(finalDist)
                        : MumbaiTransitEngine.calculateTrainFare(finalDist, fb.serviceName, trainClass);
                fb.instructions = fb.isMetro
                        ? "Board nearest Mumbai Metro station towards destination corridor · Est. " + fb.timeMins + " min"
                        : "Take nearest Suburban Local (" + fb.lineLabel + ") towards destination · Est. " + fb.timeMins + " min";
                fb.encodedPolyline = polyline;
                transitRoutes.add(fb);
            }

            double outDist = finalDist;
            int outMins = finalDuration;
            String outPoly = polyline;
            String outNote = note;
            MAIN.post(() -> cb.onResult(outDist, outMins, transitRoutes, outPoly, outNote));
        });
    }

    public static void askLocalSathiAi(String userMessage, ChatCallback cb) {
        String localReply = MumbaiPlacesData.generateOfflineBotReply(userMessage);
        if (localReply != null) {
            MAIN.post(() -> cb.onReply(localReply));
            return;
        }

        EXEC.execute(() -> {
            String key = BuildConfig.GEMINI_API_KEY;
            if (key != null && !key.isEmpty()) {
                try {
                    String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key="
                            + URLEncoder.encode(key, "UTF-8");
                    HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);

                    String prompt = "Act as LocalSathi AI, a polite Mumbai travel guide. Respond in clear, simple English in 3-4 sentences and include 1 helpful tip. Question: " + userMessage;
                    JSONObject part = new JSONObject().put("text", prompt);
                    JSONObject content = new JSONObject().put("parts", new JSONArray().put(part));
                    JSONObject payload = new JSONObject().put("contents", new JSONArray().put(content));

                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                    }

                    if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                        StringBuilder sb = new StringBuilder();
                        String ln;
                        while ((ln = br.readLine()) != null) sb.append(ln);
                        br.close();
                        JSONObject res = new JSONObject(sb.toString());
                        String text = res.getJSONArray("candidates")
                                .getJSONObject(0)
                                .getJSONObject("content")
                                .getJSONArray("parts")
                                .getJSONObject(0)
                                .optString("text", "");
                        if (!text.isEmpty()) {
                            MAIN.post(() -> cb.onReply(text));
                            conn.disconnect();
                            return;
                        }
                    }
                    conn.disconnect();
                } catch (Exception ignored) {
                }
            }

            MAIN.post(() -> cb.onReply("I am running offline right now, but I can still tell you about Mumbai beaches, temples, markets, Local Train/Taxi fares, or places like Marine Drive and Gateway of India!"));
        });
    }
}
