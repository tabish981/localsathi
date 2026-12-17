package com.localsathi.app.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapsInitializer;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.maps.android.PolyUtil;
import com.localsathi.app.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Dual map host combining Google Maps SDK (primary when key/Play Services succeed)
 * with a built-in interactive OSM/Carto WebView fallback so maps ALWAYS display cleanly.
 */
public class HybridMapHost {

    public static class MapPin {
        public final double lat;
        public final double lng;
        public final String title;
        public final String snippet;
        public final boolean highlight;

        public MapPin(double lat, double lng, String title, String snippet, boolean highlight) {
            this.lat = lat;
            this.lng = lng;
            this.title = title;
            this.snippet = snippet;
            this.highlight = highlight;
        }
    }

    public interface ReadyCallback {
        void onReady();
    }

    public interface OnPinClickListener {
        void onPinClicked(int index);
    }

    private final Fragment hostFragment;
    private final WebView webMap;
    private final View googleContainer;
    private final View toggleView;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private GoogleMap gMap;
    private boolean googleTilesLoaded = false;
    private boolean usingOsm = false;
    private boolean webLoaded = false;
    private OnPinClickListener pinClickListener;

    private final List<Marker> gMarkers = new ArrayList<>();
    private final List<String> pendingJsQueue = new ArrayList<>();

    private double lastCenterLat = 19.0760;
    private double lastCenterLng = 72.8777;
    private float lastZoom = 12.5f;
    private Double userLat = null, userLng = null;
    private List<MapPin> lastPins = new ArrayList<>();
    private Double routeOrigLat, routeOrigLng, routeDestLat, routeDestLng;
    private String routePolyline;
    private int routeColor = 0xFF38BDF8;

    public HybridMapHost(Fragment fragment, View rootView, @IdRes int googleContainerId,
                         WebView webMap, View toggleView) {
        this.hostFragment = fragment;
        this.webMap = webMap;
        View v = rootView != null ? rootView : (fragment != null ? fragment.getView() : null);
        this.googleContainer = v != null ? v.findViewById(googleContainerId) : null;
        this.toggleView = toggleView;
    }

    public HybridMapHost(Fragment fragment, @IdRes int googleContainerId,
                         WebView webMap, View toggleView) {
        this(fragment, fragment != null ? fragment.getView() : null, googleContainerId, webMap, toggleView);
    }

    public void setOnPinClickListener(OnPinClickListener listener) {
        this.pinClickListener = listener;
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    public void init(ReadyCallback onReady) {
        if (hostFragment == null || !hostFragment.isAdded()) return;
        Context ctx = hostFragment.getContext();
        if (ctx == null) return;

        try {
            MapsInitializer.initialize(ctx.getApplicationContext(), MapsInitializer.Renderer.LATEST, renderer -> {});
        } catch (Exception ignored) {}

        if (webMap != null) {
            try {
                WebSettings ws = webMap.getSettings();
                ws.setJavaScriptEnabled(true);
                ws.setDomStorageEnabled(true);
                ws.setCacheMode(WebSettings.LOAD_DEFAULT);
                webMap.addJavascriptInterface(new Object() {
                    @JavascriptInterface
                    public void onMarkerClick(int index) {
                        handler.post(() -> {
                            if (pinClickListener != null && hostFragment != null && hostFragment.isAdded()) {
                                pinClickListener.onPinClicked(index);
                            }
                        });
                    }
                }, "AndroidBridge");
                webMap.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        webLoaded = true;
                        for (String js : pendingJsQueue) {
                            if (webMap != null) webMap.evaluateJavascript(js, null);
                        }
                        pendingJsQueue.clear();
                        syncOsmState();
                    }
                });
                webMap.loadUrl("file:///android_asset/osm_map.html");
            } catch (Exception ignored) {}
        }

        if (toggleView != null) {
            toggleView.setOnClickListener(v -> {
                if (hostFragment == null) return;
                Context currentCtx = hostFragment.getContext();
                if (currentCtx == null) return;
                setUseOsm(!usingOsm);
                String msg = currentCtx.getString(usingOsm ? R.string.map_mode_osm : R.string.map_mode_google);
                Toast.makeText(currentCtx, msg, Toast.LENGTH_SHORT).show();
            });
            updateToggleUi();
        }

        if (googleContainer != null) {
            googleContainer.post(() -> {
                if (hostFragment == null || !hostFragment.isAdded() || hostFragment.isStateSaved()) return;
                try {
                    SupportMapFragment mapFrag = SupportMapFragment.newInstance();
                    hostFragment.getChildFragmentManager()
                            .beginTransaction()
                            .replace(googleContainer.getId(), mapFrag)
                            .commitAllowingStateLoss();

                    mapFrag.getMapAsync(googleMap -> {
                        if (hostFragment == null || !hostFragment.isAdded()) return;
                        gMap = googleMap;
                        Context c = hostFragment.getContext();
                        if (c != null) {
                            int nightMask = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
                            if (nightMask == Configuration.UI_MODE_NIGHT_YES) {
                                try {
                                    gMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(c, R.raw.map_style_dark));
                                } catch (Exception ignored) {}
                            } else {
                                gMap.setMapStyle(null);
                            }
                        }
                        gMap.getUiSettings().setZoomControlsEnabled(true);
                        gMap.getUiSettings().setCompassEnabled(true);
                        gMap.getUiSettings().setMapToolbarEnabled(false);

                        gMap.setOnMarkerClickListener(marker -> {
                            Object tag = marker.getTag();
                            if (tag instanceof Integer && pinClickListener != null) {
                                pinClickListener.onPinClicked((Integer) tag);
                            }
                            return false;
                        });

                        gMap.setOnMapLoadedCallback(() -> googleTilesLoaded = true);

                        syncGoogleState();
                        if (onReady != null) onReady.onReady();
                    });
                } catch (Exception e) {
                    setUseOsm(true);
                }
            });
        } else {
            setUseOsm(true);
        }

        handler.postDelayed(() -> {
            if (hostFragment != null && hostFragment.isAdded() && !googleTilesLoaded && !usingOsm) {
                setUseOsm(true);
            }
        }, 3200);
    }

    public void setUseOsm(boolean osm) {
        this.usingOsm = osm;
        if (osm) {
            if (googleContainer != null) googleContainer.setVisibility(View.INVISIBLE);
            if (webMap != null) webMap.setVisibility(View.VISIBLE);
            syncOsmState();
        } else {
            if (webMap != null) webMap.setVisibility(View.GONE);
            if (googleContainer != null) googleContainer.setVisibility(View.VISIBLE);
            syncGoogleState();
        }
        updateToggleUi();
    }

    private void updateToggleUi() {
        if (toggleView instanceof TextView && hostFragment != null && hostFragment.isAdded()) {
            ((TextView) toggleView).setText(hostFragment.getString(
                    usingOsm ? R.string.map_mode_osm : R.string.map_mode_google));
        }
    }

    public void setMyLocationEnabled(boolean enabled) {
        if (gMap != null) {
            try {
                gMap.setMyLocationEnabled(enabled);
            } catch (SecurityException ignored) {}
        }
    }

    public void setUserLocation(double lat, double lng) {
        this.userLat = lat;
        this.userLng = lng;
        if (webLoaded) {
            runJs("window.LocalMap && LocalMap.setUserLocation(" + lat + "," + lng + ");");
        }
    }

    public void moveCamera(double lat, double lng, float zoom) {
        this.lastCenterLat = lat;
        this.lastCenterLng = lng;
        this.lastZoom = zoom;
        if (gMap != null) {
            try {
                gMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), zoom));
            } catch (Exception ignored) {}
        }
        runJs("window.LocalMap && LocalMap.setCenter(" + lat + "," + lng + "," + zoom + ");");
    }

    public void showPins(List<MapPin> pins) {
        this.lastPins = pins != null ? new ArrayList<>(pins) : new ArrayList<>();
        syncGooglePins();
        syncOsmPins();
    }

    public void focusPin(int index) {
        if (index < 0 || index >= lastPins.size()) return;
        MapPin p = lastPins.get(index);
        moveCamera(p.lat, p.lng, 15.5f);
        if (!usingOsm && index < gMarkers.size()) {
            try {
                gMarkers.get(index).showInfoWindow();
            } catch (Exception ignored) {}
        }
    }

    public void showRoute(double origLat, double origLng, double destLat, double destLng,
                          String encodedPoly, int colorArgb) {
        this.routeOrigLat = origLat;
        this.routeOrigLng = origLng;
        this.routeDestLat = destLat;
        this.routeDestLng = destLng;
        this.routePolyline = encodedPoly;
        this.routeColor = colorArgb;

        List<MapPin> endPins = new ArrayList<>();
        endPins.add(new MapPin(origLat, origLng, "Start", "Origin", true));
        endPins.add(new MapPin(destLat, destLng, "Destination", "Target", false));
        this.lastPins = endPins;

        syncGoogleState();
        syncOsmState();
    }

    private void syncGoogleState() {
        if (gMap == null) return;
        try {
            if (routeOrigLat != null && routeDestLat != null) {
                gMap.clear();
                gMarkers.clear();
                LatLng orig = new LatLng(routeOrigLat, routeOrigLng);
                LatLng dest = new LatLng(routeDestLat, routeDestLng);
                gMap.addMarker(new MarkerOptions().position(orig).title("Start")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
                gMap.addMarker(new MarkerOptions().position(dest).title("Destination"));

                if (routePolyline != null && !routePolyline.isEmpty()) {
                    List<LatLng> pts = PolyUtil.decode(routePolyline);
                    gMap.addPolyline(new PolylineOptions().addAll(pts).width(10f).color(routeColor));
                } else {
                    gMap.addPolyline(new PolylineOptions().add(orig, dest).width(8f).color(0xFFFFD700));
                }
                if (Math.abs(orig.latitude - dest.latitude) < 0.0002 && Math.abs(orig.longitude - dest.longitude) < 0.0002) {
                    gMap.animateCamera(CameraUpdateFactory.newLatLngZoom(orig, 15f));
                } else {
                    try {
                        LatLngBounds bounds = new LatLngBounds.Builder().include(orig).include(dest).build();
                        int w = googleContainer != null ? googleContainer.getWidth() : 0;
                        int h = googleContainer != null ? googleContainer.getHeight() : 0;
                        if (w > 100 && h > 100) {
                            gMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 90));
                        } else {
                            gMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 600, 380, 70));
                        }
                    } catch (Exception e) {
                        gMap.animateCamera(CameraUpdateFactory.newLatLngZoom(orig, 13f));
                    }
                }
            } else {
                syncGooglePins();
                gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lastCenterLat, lastCenterLng), lastZoom));
            }
        } catch (Exception ignored) {}
    }

    private void syncGooglePins() {
        if (gMap == null) return;
        try {
            for (Marker m : gMarkers) m.remove();
            gMarkers.clear();
            for (int i = 0; i < lastPins.size(); i++) {
                MapPin p = lastPins.get(i);
                Marker m = gMap.addMarker(new MarkerOptions()
                        .position(new LatLng(p.lat, p.lng))
                        .title(p.title)
                        .snippet(p.snippet)
                        .icon(BitmapDescriptorFactory.defaultMarker(p.highlight
                                ? BitmapDescriptorFactory.HUE_AZURE
                                : BitmapDescriptorFactory.HUE_RED)));
                if (m != null) {
                    m.setTag(i);
                    gMarkers.add(m);
                }
            }
            if (!gMarkers.isEmpty()) {
                gMarkers.get(0).showInfoWindow();
            }
        } catch (Exception ignored) {}
    }

    private void syncOsmState() {
        if (userLat != null && userLng != null) {
            runJs("window.LocalMap && LocalMap.setUserLocation(" + userLat + "," + userLng + ");");
        }
        syncOsmPins();
        if (routeOrigLat != null && routeDestLat != null) {
            try {
                JSONArray ptsArr = new JSONArray();
                if (routePolyline != null && !routePolyline.isEmpty()) {
                    for (LatLng ll : PolyUtil.decode(routePolyline)) {
                        ptsArr.put(new JSONArray().put(ll.latitude).put(ll.longitude));
                    }
                } else {
                    ptsArr.put(new JSONArray().put(routeOrigLat).put(routeOrigLng));
                    ptsArr.put(new JSONArray().put(routeDestLat).put(routeDestLng));
                }
                String hex = String.format("#%06X", (0xFFFFFF & routeColor));
                runJs("window.LocalMap && LocalMap.setRoute(" + ptsArr + ", '" + hex + "');");
            } catch (Exception ignored) {}
        } else {
            runJs("window.LocalMap && LocalMap.setCenter(" + lastCenterLat + "," + lastCenterLng + "," + lastZoom + ");");
        }
    }

    private void syncOsmPins() {
        try {
            JSONArray arr = new JSONArray();
            for (MapPin p : lastPins) {
                JSONObject o = new JSONObject();
                o.put("lat", p.lat);
                o.put("lng", p.lng);
                o.put("title", p.title);
                o.put("sub", p.snippet);
                o.put("color", p.highlight ? "#0EA5E9" : "#EF4444");
                arr.put(o);
            }
            runJs("window.LocalMap && LocalMap.setMarkers(" + arr + ");");
        } catch (Exception ignored) {}
    }

    private void runJs(String js) {
        if (webMap == null) return;
        if (!webLoaded) {
            pendingJsQueue.add(js);
            return;
        }
        try {
            webMap.evaluateJavascript(js, null);
        } catch (Exception ignored) {}
    }

    public void destroy() {
        handler.removeCallbacksAndMessages(null);
    }
}
