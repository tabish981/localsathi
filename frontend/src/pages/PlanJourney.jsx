import { useEffect, useRef, useState } from "react";
import { useNavigate, useLocation } from "react-router-dom";
import { useLanguage } from "../context/LanguageContext";
import { loadGoogleMaps } from "../utils/LoadGoogleMaps";
import {
  MdTrain,
  MdDirectionsSubway,
  MdMyLocation,
  MdWarningAmber,
  MdNightlight,
  MdInfoOutline
} from "react-icons/md";
import "../styles/planJourney.css";

const escapeHtml = (value) => String(value ?? "").replace(/[&<>"']/g, (char) => ({
  "&": "&amp;",
  "<": "&lt;",
  ">": "&gt;",
  '"': "&quot;",
  "'": "&#39;"
}[char]));

export default function PlanJourney() {
  const navigate = useNavigate();
  const location = useLocation();
  const { t } = useLanguage();

  const fromRef = useRef(null);
  const toRef = useRef(null);
  const mapRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const rendererRef = useRef(null);
  const infoWindowRef = useRef(null);
  const wayMarkerRef = useRef(null);

  // Track exact label <-> LatLng so re-typing invalidates stale coords cleanly
  const fromCacheRef = useRef({ label: "", loc: null });
  const toCacheRef = useRef({ label: "", loc: null });
  const autoTriggeredRef = useRef(false);

  const [googleApi, setGoogleApi] = useState(null);
  const [map, setMap] = useState(null);
  const [directionsRenderer, setDirectionsRenderer] = useState(null);

  const [fromLoc, setFromLoc] = useState(null);
  const [toLoc, setToLoc] = useState(null);
  const [distance, setDistance] = useState(0);
  const [searched, setSearched] = useState(false);
  const [isSearching, setIsSearching] = useState(false);
  const [selectedMode, setSelectedMode] = useState(null);
  const [results, setResults] = useState({});
  const [transitRoutes, setTransitRoutes] = useState([]);
  const [selectedRouteIdx, setSelectedRouteIdx] = useState(0);
  const [transitFallbackNote, setTransitFallbackNote] = useState("");
  const [numTravelers, setNumTravelers] = useState(1);
  const [mustVisitPlaces, setMustVisitPlaces] = useState([]);
  const [selectedWayIdx, setSelectedWayIdx] = useState(null);

  // Mumbai Transit Assistant States
  const [trainClass, setTrainClass] = useState("second"); // second | first | ac
  const [nightFare, setNightFare] = useState(() => {
    const h = new Date().getHours();
    return h >= 0 && h < 5;
  });
  const [showFareSheet, setShowFareSheet] = useState(false);

  const isMetroName = (name = "") => {
    const n = name.toLowerCase();
    return (
      n.includes("metro") ||
      n.includes("subway") ||
      n.includes("aqua line") ||
      n.includes("line 1") ||
      n.includes("line 2") ||
      n.includes("line 3") ||
      n.includes("line 7")
    );
  };

  const resolveTextToLatLng = async (google, rawText, mapInstance = mapInstanceRef.current) => {
    const text = (rawText || "").trim();
    if (!text || !google?.maps) return null;

    const geocoder = new google.maps.Geocoder();
    const mumbaiBounds = new google.maps.LatLngBounds(
      new google.maps.LatLng(18.85, 72.75),
      new google.maps.LatLng(19.35, 73.05)
    );

    const tryGeocode = (address) =>
      new Promise((resolve) => {
        geocoder.geocode({ address, bounds: mumbaiBounds, region: "IN" }, (res, status) => {
          if (status === "OK" && res?.[0]?.geometry?.location) {
            resolve(res[0].geometry.location);
          } else {
            resolve(null);
          }
        });
      });

    const lower = text.toLowerCase();
    if (!lower.includes("mumbai") && !lower.includes(",")) {
      const mumbaiMatch = await tryGeocode(`${text}, Mumbai, Maharashtra, India`);
      if (mumbaiMatch) return mumbaiMatch;
    }

    const directMatch = await tryGeocode(text);
    if (directMatch) return directMatch;

    // Fallback: Places findPlaceFromQuery handles POI / restaurant / landmark names reliably
    if (mapInstance && google.maps.places?.PlacesService) {
      const placesMatch = await new Promise((resolve) => {
        const svc = new google.maps.places.PlacesService(mapInstance);
        svc.findPlaceFromQuery(
          {
            query: lower.includes("mumbai") ? text : `${text}, Mumbai`,
            fields: ["geometry", "name"],
            locationBias: mumbaiBounds
          },
          (res, status) => {
            if (status === google.maps.places.PlacesServiceStatus.OK && res?.[0]?.geometry?.location) {
              resolve(res[0].geometry.location);
            } else {
              resolve(null);
            }
          }
        );
      });
      if (placesMatch) return placesMatch;
    }

    return null;
  };

  const reverseGeocodeToInput = (google, latLng, inputRef, cacheRef, fallbackLabel = "My Current Location") => {
    if (!google?.maps || !inputRef?.current) return;
    inputRef.current.value = fallbackLabel;
    cacheRef.current = { label: fallbackLabel, loc: latLng };

    const geocoder = new google.maps.Geocoder();
    geocoder.geocode({ location: latLng }, (res, status) => {
      if (status === "OK" && res?.[0]?.formatted_address && inputRef.current) {
        // Only overwrite if user hasn't started typing something else
        if (inputRef.current.value === fallbackLabel) {
          const addr = res[0].formatted_address;
          inputRef.current.value = addr;
          cacheRef.current = { label: addr, loc: latLng };
        }
      }
    });
  };

  useEffect(() => {
    let mounted = true;
    autoTriggeredRef.current = false;

    loadGoogleMaps()
      .then(async (google) => {
        if (!mounted || !mapRef.current) return;
        setGoogleApi(google);

        let m = mapInstanceRef.current;
        let renderer = rendererRef.current;

        if (!m) {
          m = new google.maps.Map(mapRef.current, {
            center: { lat: 19.076, lng: 72.8777 },
            zoom: 12,
            mapTypeControl: false,
            streetViewControl: false
          });
          mapInstanceRef.current = m;
          setMap(m);
          infoWindowRef.current = new google.maps.InfoWindow();

          renderer = new google.maps.DirectionsRenderer();
          renderer.setMap(m);
          rendererRef.current = renderer;
          setDirectionsRenderer(renderer);

          const mumbaiBounds = new google.maps.LatLngBounds(
            new google.maps.LatLng(18.85, 72.75),
            new google.maps.LatLng(19.35, 73.05)
          );

          const fromAuto = new google.maps.places.Autocomplete(fromRef.current, {
            bounds: mumbaiBounds
          });
          fromAuto.addListener("place_changed", () => {
            const p = fromAuto.getPlace();
            if (p?.geometry?.location) {
              const label = fromRef.current?.value?.trim() || p.name || "";
              fromCacheRef.current = { label, loc: p.geometry.location };
              setFromLoc(p.geometry.location);
            }
          });

          const toAuto = new google.maps.places.Autocomplete(toRef.current, {
            bounds: mumbaiBounds
          });
          toAuto.addListener("place_changed", () => {
            const p = toAuto.getPlace();
            if (p?.geometry?.location) {
              const label = toRef.current?.value?.trim() || p.name || "";
              toCacheRef.current = { label, loc: p.geometry.location };
              setToLoc(p.geometry.location);
            }
          });
        }

        const state = location.state;
        if (!state) return;

        // 1. Resolve Destination from state (toCoords or toQuery or to)
        let resolvedTo = null;
        const destLabel = (state.toQuery || state.to || "").trim();
        if (destLabel && toRef.current) {
          toRef.current.value = destLabel;
        }
        if (state.toCoords?.lat != null && state.toCoords?.lng != null) {
          resolvedTo = new google.maps.LatLng(state.toCoords.lat, state.toCoords.lng);
        } else if (destLabel) {
          resolvedTo = await resolveTextToLatLng(google, destLabel, m);
        }

        if (!mounted) return;
        if (resolvedTo) {
          toCacheRef.current = { label: destLabel, loc: resolvedTo };
          setToLoc(resolvedTo);
        }

        // 2. Resolve Source from state (fromCoords or from) OR auto-detect current GPS
        let resolvedFrom = null;
        if (state.fromCoords?.lat != null && state.fromCoords?.lng != null) {
          resolvedFrom = new google.maps.LatLng(state.fromCoords.lat, state.fromCoords.lng);
          reverseGeocodeToInput(
            google,
            resolvedFrom,
            fromRef,
            fromCacheRef,
            state.fromQuery || "My Current Location"
          );
        } else if (state.from) {
          const fromText = state.from.trim();
          if (fromRef.current) fromRef.current.value = fromText;
          resolvedFrom = await resolveTextToLatLng(google, fromText, m);
          if (resolvedFrom) {
            fromCacheRef.current = { label: fromText, loc: resolvedFrom };
          }
        } else if (resolvedTo && navigator.geolocation) {
          // Coming from City Guide or Home where only destination was selected: auto-fill GPS source
          resolvedFrom = await new Promise((resolve) => {
            navigator.geolocation.getCurrentPosition(
              (pos) => {
                const latLng = new google.maps.LatLng(pos.coords.latitude, pos.coords.longitude);
                reverseGeocodeToInput(google, latLng, fromRef, fromCacheRef, "My Current Location");
                resolve(latLng);
              },
              () => resolve(null),
              { enableHighAccuracy: true, timeout: 5000 }
            );
          });
        }

        if (!mounted) return;
        if (resolvedFrom) {
          setFromLoc(resolvedFrom);
        }

        // 3. Auto-run route search when both source & destination are ready
        if (resolvedFrom && resolvedTo && !autoTriggeredRef.current) {
          autoTriggeredRef.current = true;
          runSearchWithCoords(resolvedFrom, resolvedTo, google, m, renderer);
        } else if (resolvedTo && !resolvedFrom) {
          m.panTo(resolvedTo);
          m.setZoom(14);
        }
      })
      .catch((err) => console.error("Maps load error:", err));

    return () => {
      mounted = false;
    };
  }, [location.state]);

  const useCurrentGpsForSource = () => {
    if (!navigator.geolocation || !googleApi) return;
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const latLng = new googleApi.maps.LatLng(pos.coords.latitude, pos.coords.longitude);
        reverseGeocodeToInput(googleApi, latLng, fromRef, fromCacheRef, "My Current Location");
        setFromLoc(latLng);
      },
      () => alert("Could not access GPS location. Please enter source manually."),
      { enableHighAccuracy: true }
    );
  };

  const calculateTrainFare = (d, serviceName = "", cls = trainClass) => {
    if (isMetroName(serviceName)) {
      if (d <= 3) return 10;
      if (d <= 12) return 20;
      if (d <= 18) return 30;
      if (d <= 24) return 40;
      if (d <= 30) return 50;
      if (d <= 36) return 60;
      return 70;
    }

    let baseSecond = 40;
    if (d <= 10) baseSecond = 5;
    else if (d <= 25) baseSecond = 10;
    else if (d <= 45) baseSecond = 15;
    else if (d <= 65) baseSecond = 20;
    else if (d <= 85) baseSecond = 25;
    else if (d <= 105) baseSecond = 30;
    else if (d <= 125) baseSecond = 35;

    if (cls === "first") return Math.max(25, Math.round(baseSecond * 5));
    if (cls === "ac") return Math.max(35, Math.round(baseSecond * 6.5));
    return baseSecond;
  };

  const calculateMetroFare = (d) => {
    if (d <= 3) return 10;
    if (d <= 12) return 20;
    if (d <= 18) return 30;
    if (d <= 24) return 40;
    if (d <= 30) return 50;
    if (d <= 36) return 60;
    return 70;
  };

  const busFare = (d) => {
    if (d <= 5) return 5;
    if (d <= 10) return 10;
    if (d <= 15) return 15;
    if (d <= 20) return 20;
    if (d <= 25) return 25;
    return 30;
  };

  const taxiFare = (d, isNight = nightFare) => {
    let fare = d <= 1.5 ? 28 : 28 + (d - 1.5) * 18.66;
    if (isNight) fare *= 1.25;
    return Math.ceil(fare);
  };

  const autoFare = (d, isNight = nightFare) => {
    let fare = d <= 1.5 ? 23 : 23 + (d - 1.5) * 15.33;
    if (isNight) fare *= 1.25;
    return Math.ceil(fare);
  };

  const isSouthMumbaiZone = (() => {
    const fLat = fromLoc?.lat?.();
    const tLat = toLoc?.lat?.();
    return (typeof fLat === "number" && fLat < 19.045) || (typeof tLat === "number" && tLat < 19.045);
  })();

  const isPeakRushHour = (() => {
    const now = new Date();
    const val = now.getHours() + now.getMinutes() / 60;
    return (val >= 8.5 && val <= 11) || (val >= 17.5 && val <= 20.5);
  })();

  const detectLineBadge = (serviceName = "") => {
    const s = serviceName.toLowerCase();
    if (s.includes("western") || s.includes("wr")) return { label: "Western Line", color: "#2563eb" };
    if (s.includes("central") || s.includes("cr")) return { label: "Central Line", color: "#dc2626" };
    if (s.includes("harbour") || s.includes("hr")) return { label: "Harbour Line", color: "#059669" };
    if (isMetroName(s)) return { label: "Mumbai Metro", color: "#0ea5e9" };
    return { label: "Suburban Rail", color: "#4f46e5" };
  };

  const fetchMustVisitPlacesAlongRoute = async (path, google = googleApi, mapInst = mapInstanceRef.current) => {
    if (!google || !mapInst || !path || path.length === 0) return;
    const service = new google.maps.places.PlacesService(mapInst);

    const points = [];
    if (path.length > 5) {
      points.push(path[Math.floor(path.length * 0.25)]);
      points.push(path[Math.floor(path.length * 0.5)]);
      points.push(path[Math.floor(path.length * 0.75)]);
    } else {
      points.push(path[Math.floor(path.length / 2)]);
    }

    let allPlaces = [];
    let seenPlaces = new Set();

    for (const pt of points) {
      await new Promise((resolve) => {
        service.nearbySearch(
          { location: pt, radius: 5000, keyword: "tourist attraction famous places to visit" },
          (res, status) => {
            if (status === google.maps.places.PlacesServiceStatus.OK && res) {
              res.forEach((place) => {
                if (!seenPlaces.has(place.place_id)) {
                  seenPlaces.add(place.place_id);
                  allPlaces.push(place);
                }
              });
            }
            setTimeout(resolve, 350);
          }
        );
      });
    }

    allPlaces.sort((a, b) => (b.rating || 0) - (a.rating || 0));
    setMustVisitPlaces(allPlaces.slice(0, 8));
  };

  const focusWayPlaceOnMap = (place, idx) => {
    const activeMap = mapInstanceRef.current || map;
    if (!activeMap || !googleApi || !place?.geometry?.location) return;
    setSelectedWayIdx(idx);

    if (wayMarkerRef.current) {
      wayMarkerRef.current.setMap(null);
    }

    const pos = place.geometry.location;
    const marker = new googleApi.maps.Marker({
      position: pos,
      map: activeMap,
      title: place.name,
      animation: googleApi.maps.Animation.DROP
    });
    wayMarkerRef.current = marker;

    activeMap.panTo(pos);
    if (activeMap.getZoom() < 14) activeMap.setZoom(14);

    if (infoWindowRef.current) {
      let isOpen = null;
      try {
        isOpen = place.opening_hours?.isOpen?.() ?? null;
      } catch {
        isOpen = null;
      }
      const statusHtml =
        isOpen === true
          ? `<span style="color:#16a34a;font-weight:700;">Open Now</span>`
          : isOpen === false
          ? `<span style="color:#dc2626;font-weight:700;">Closed</span>`
          : "";

      infoWindowRef.current.setContent(`
        <div style="font-family:Inter,sans-serif;max-width:210px;color:#0f172a;">
          <div style="font-weight:800;font-size:14px;margin-bottom:4px;">${escapeHtml(place.name)}</div>
          <div style="font-size:12px;color:#475569;margin-bottom:6px;">${escapeHtml(place.vicinity || "")}</div>
          <div style="display:flex;gap:8px;font-size:12px;margin-bottom:8px;">
            <span>⭐ ${place.rating || "New"}</span>
            ${statusHtml}
          </div>
          <a href="https://www.google.com/maps/search/?api=1&query=${pos.lat()},${pos.lng()}"
             target="_blank" rel="noopener noreferrer"
             style="display:inline-block;padding:6px 10px;background:#0f4c81;color:#fff;border-radius:8px;text-decoration:none;font-size:12px;font-weight:700;">
            Open in Maps ↗
          </a>
        </div>
      `);
      infoWindowRef.current.open(activeMap, marker);
    }
  };

  const extractTransitRoutes = (result, mode) => {
    const processedRoutes = [];
    const seenRoutes = new Set();

    result.routes.forEach((r, routeIndex) => {
      const l = r.legs[0];
      let railDist = 0;
      let serviceNames = [];
      let hasMetro = false;
      let hasLocalTrain = false;
      let routeSteps = [];

      l.steps.forEach((s) => {
        if (s.travel_mode === "TRANSIT" && s.transit_details) {
          const td = s.transit_details;
          const type = td.line?.vehicle?.type || "";
          const rawName = td.line?.short_name || td.line?.name || "Transit";
          const isRailVehicle =
            type === "HEAVY_RAIL" ||
            type === "SUBWAY" ||
            type === "COMMUTER_TRAIN" ||
            type === "RAIL" ||
            type === "TRAM" ||
            rawName.toLowerCase().includes("train") ||
            rawName.toLowerCase().includes("metro") ||
            rawName.toLowerCase().includes("line");

          if (isRailVehicle) {
            railDist += s.distance.value / 1000;
            serviceNames.push(rawName);
            if (type === "SUBWAY" || isMetroName(rawName)) {
              hasMetro = true;
              routeSteps.push(`🚇 Board ${rawName} from ${td.departure_stop.name} to ${td.arrival_stop.name}`);
            } else {
              hasLocalTrain = true;
              routeSteps.push(`🚆 Board ${rawName} from ${td.departure_stop.name} to ${td.arrival_stop.name}`);
            }
          } else {
            routeSteps.push(`🚌 Take ${rawName} from ${td.departure_stop.name}`);
          }
        } else if (s.travel_mode === "WALKING") {
          routeSteps.push(`🚶 ${s.instructions.replace(/<[^>]*>?/gm, "")}`);
        }
      });

      if (serviceNames.length === 0) return;

      const serviceNameStr = [...new Set(serviceNames)].join(" + ");
      const totalDist = l.distance.value / 1000;
      const time = l.duration.value / 60;
      const routeKey = `${serviceNameStr}-${Math.round(time)}`;
      const effectiveDist = railDist > 0 ? railDist : totalDist;

      if (!seenRoutes.has(routeKey)) {
        seenRoutes.add(routeKey);
        processedRoutes.push({
          id: routeIndex,
          routeIndex,
          serviceName: serviceNameStr,
          distance: totalDist,
          trainDist: effectiveDist,
          time,
          cost:
            mode === "Metro"
              ? calculateMetroFare(effectiveDist)
              : calculateTrainFare(effectiveDist, serviceNameStr, trainClass),
          instructions: routeSteps.join("  ➔  "),
          isMetro: hasMetro && !hasLocalTrain,
          hasLocalTrain
        });
      }
    });

    // When user chooses Train, sort Suburban Local Train routes ahead of Metro routes
    if (mode === "Train") {
      processedRoutes.sort((a, b) => Number(b.hasLocalTrain) - Number(a.hasLocalTrain));
    }

    return processedRoutes;
  };

  const mapNavigation = (
    mode,
    isInitialSearch = false,
    overrideFrom = null,
    overrideTo = null,
    googleOverride = null,
    mapOverride = null,
    rendererOverride = null
  ) => {
    const g = googleOverride || googleApi;
    const m = mapOverride || mapInstanceRef.current || map;
    const renderer = rendererOverride || rendererRef.current || directionsRenderer;
    const origin = overrideFrom || fromLoc;
    const destination = overrideTo || toLoc;

    if (!g || !renderer || !origin || !destination) return;

    const travelModeMapping = {
      Train: g.maps.TravelMode.TRANSIT,
      Metro: g.maps.TravelMode.TRANSIT,
      Bus: g.maps.TravelMode.TRANSIT,
      Walk: g.maps.TravelMode.WALKING,
      Taxi: g.maps.TravelMode.DRIVING,
      Cab: g.maps.TravelMode.DRIVING
    };

    const directionsService = new g.maps.DirectionsService();
    setTransitFallbackNote("");

    const buildRouteOptions = (transitModes) => {
      const opts = {
        origin,
        destination,
        travelMode: travelModeMapping[mode] || g.maps.TravelMode.DRIVING
      };
      if (transitModes) {
        opts.transitOptions = {
          modes: transitModes,
          routingPreference: g.maps.TransitRoutePreference.FEWER_TRANSFERS
        };
        opts.provideRouteAlternatives = true;
      }
      return opts;
    };

    const handleDirectionsResult = (result, status, usedFallback = false) => {
      if (status !== g.maps.DirectionsStatus.OK || !result?.routes?.length) {
        if (mode === "Train" && !usedFallback) {
          // Only fall back to general transit (including Metro/Bus) if Suburban Rail has ZERO_RESULTS
          directionsService.route(
            buildRouteOptions([g.maps.TransitMode.RAIL, g.maps.TransitMode.SUBWAY, g.maps.TransitMode.BUS]),
            (fbRes, fbStatus) => {
              if (fbStatus === g.maps.DirectionsStatus.OK) {
                setTransitFallbackNote("No direct Local Train route found for these stops; showing Metro/Transit fallback.");
                handleDirectionsResult(fbRes, fbStatus, true);
              }
            }
          );
        }
        return;
      }

      if (mode === "Train" || mode === "Metro") {
        const processedRoutes = extractTransitRoutes(result, mode);
        const preferredIdx = processedRoutes.length > 0 ? processedRoutes[0].routeIndex : 0;

        renderer.setDirections(result);
        renderer.setRouteIndex(preferredIdx);
        setSelectedRouteIdx(preferredIdx);

        if (isInitialSearch && result.routes[preferredIdx]?.overview_path) {
          fetchMustVisitPlacesAlongRoute(result.routes[preferredIdx].overview_path, g, m);
        }

        const leg = result.routes[preferredIdx].legs[0];
        const realDist = leg.distance.value / 1000;
        const realTime = leg.duration.value / 60;
        setDistance(realDist);

        setTransitRoutes(processedRoutes);
        if (processedRoutes.length > 0) {
          setResults((prev) => ({
            ...prev,
            [mode]: {
              ...prev[mode],
              cost: processedRoutes[0].cost,
              time: processedRoutes[0].time,
              serviceName: processedRoutes[0].serviceName
            }
          }));
        } else {
          setResults((prev) => ({
            ...prev,
            [mode]: {
              ...prev[mode],
              time: realTime,
              cost: mode === "Metro" ? calculateMetroFare(realDist) : calculateTrainFare(realDist, "", trainClass)
            }
          }));
        }
      } else {
        renderer.setDirections(result);
        renderer.setRouteIndex(0);

        if (isInitialSearch && result.routes[0]?.overview_path) {
          fetchMustVisitPlacesAlongRoute(result.routes[0].overview_path, g, m);
        }

        const leg = result.routes[0].legs[0];
        const realDist = leg.distance.value / 1000;
        const realTime = leg.duration.value / 60;
        setDistance(realDist);

        setResults((prev) => {
          let newCost = 0;
          if (mode === "Bus") newCost = busFare(realDist);
          else if (mode === "Taxi") newCost = taxiFare(realDist, nightFare);
          else if (mode === "Cab") newCost = Math.ceil(80 + realDist * 18);
          else if (mode === "Walk") newCost = 0;

          return { ...prev, [mode]: { ...prev[mode], cost: newCost, time: realTime } };
        });
      }
    };

    if (mode === "Train") {
      // Strictly request Local Train / Rail first (exclude SUBWAY so Metro doesn't hijack Train)
      directionsService.route(
        buildRouteOptions([g.maps.TransitMode.TRAIN, g.maps.TransitMode.RAIL]),
        (res, status) => handleDirectionsResult(res, status, false)
      );
    } else if (mode === "Metro") {
      directionsService.route(
        buildRouteOptions([g.maps.TransitMode.SUBWAY]),
        (res, status) => handleDirectionsResult(res, status, true)
      );
    } else if (mode === "Bus") {
      directionsService.route(
        buildRouteOptions([g.maps.TransitMode.BUS]),
        (res, status) => handleDirectionsResult(res, status, true)
      );
    } else {
      directionsService.route(
        buildRouteOptions(null),
        (res, status) => handleDirectionsResult(res, status, true)
      );
    }
  };

  useEffect(() => {
    if (!searched || distance <= 0) return;

    setTransitRoutes((prev) =>
      prev.map((r) => ({
        ...r,
        cost:
          selectedMode === "Metro"
            ? calculateMetroFare(r.trainDist || r.distance)
            : calculateTrainFare(r.trainDist || r.distance, r.serviceName, trainClass)
      }))
    );

    setResults((prev) => {
      if (!prev.Train || !prev.Taxi) return prev;
      return {
        ...prev,
        Train: {
          ...prev.Train,
          cost: calculateTrainFare(distance, prev.Train.serviceName || "", trainClass)
        },
        Taxi: {
          ...prev.Taxi,
          cost: taxiFare(distance, nightFare)
        }
      };
    });
  }, [trainClass, nightFare]);

  const runSearchWithCoords = (
    resolvedFrom,
    resolvedTo,
    googleOverride = null,
    mapOverride = null,
    rendererOverride = null
  ) => {
    const g = googleOverride || googleApi;
    if (!g?.maps?.geometry) return;

    setIsSearching(true);
    setSelectedWayIdx(null);
    setMustVisitPlaces([]);
    if (wayMarkerRef.current) {
      wayMarkerRef.current.setMap(null);
      wayMarkerRef.current = null;
    }

    setTimeout(() => {
      const d = g.maps.geometry.spherical.computeDistanceBetween(resolvedFrom, resolvedTo) / 1000;
      setDistance(d);
      setSearched(true);
      setIsSearching(false);

      const initialResults = {
        Train: { time: (d / 35) * 60, cost: calculateTrainFare(d, "", trainClass), serviceName: "Calculating..." },
        Metro: { time: (d / 32) * 60, cost: calculateMetroFare(d), serviceName: "Metro" },
        Bus: { time: (d / 20) * 60, cost: busFare(d) },
        Walk: { time: (d / 5) * 60, cost: 0 },
        Taxi: { time: (d / 25) * 60, cost: taxiFare(d, nightFare) },
        Cab: { time: (d / 30) * 60, cost: Math.ceil(80 + d * 18) }
      };
      setResults(initialResults);
      setTransitRoutes([]);
      const firstMode = "Train";
      setSelectedMode(firstMode);
      mapNavigation(firstMode, true, resolvedFrom, resolvedTo, g, mapOverride, rendererOverride);

      const token = localStorage.getItem("token");
      if (token) {
        fetch("/api/trips", {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "Authorization": `Bearer ${token}`
          },
          body: JSON.stringify({
            from: fromRef.current?.value || "Current Location",
            to: toRef.current?.value || "Destination",
            mode: firstMode,
            distance: d.toFixed(2),
            cost: initialResults[firstMode].cost.toString()
          })
        }).catch((err) => console.error("Error saving trip:", err));
      }
    }, 450);
  };

  const searchJourney = async () => {
    const fromText = fromRef.current?.value?.trim() || "";
    const toText = toRef.current?.value?.trim() || "";

    if (!googleApi) {
      alert("Maps is still loading. Please try again in a moment.");
      return;
    }

    if (!toText) {
      alert(t("select_locations") || "Please enter your destination.");
      return;
    }

    setIsSearching(true);

    // If source input is empty, try auto-detecting GPS automatically before showing any error
    let resolvedFrom =
      fromCacheRef.current.loc && fromCacheRef.current.label === fromText
        ? fromCacheRef.current.loc
        : null;

    if (!resolvedFrom && fromText) {
      resolvedFrom = await resolveTextToLatLng(googleApi, fromText, mapInstanceRef.current);
      if (resolvedFrom) {
        fromCacheRef.current = { label: fromText, loc: resolvedFrom };
      }
    } else if (!resolvedFrom && !fromText && navigator.geolocation) {
      resolvedFrom = await new Promise((resolve) => {
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            const latLng = new googleApi.maps.LatLng(pos.coords.latitude, pos.coords.longitude);
            reverseGeocodeToInput(googleApi, latLng, fromRef, fromCacheRef, "My Current Location");
            resolve(latLng);
          },
          () => resolve(null),
          { enableHighAccuracy: true, timeout: 5000 }
        );
      });
    }

    let resolvedTo =
      toCacheRef.current.loc && toCacheRef.current.label === toText
        ? toCacheRef.current.loc
        : null;

    if (!resolvedTo) {
      resolvedTo = await resolveTextToLatLng(googleApi, toText, mapInstanceRef.current);
      if (resolvedTo) {
        toCacheRef.current = { label: toText, loc: resolvedTo };
      }
    }

    if (!resolvedFrom || !resolvedTo) {
      setIsSearching(false);
      alert(
        !resolvedFrom
          ? "Please enter a valid starting location or allow GPS access."
          : "Could not locate the destination. Try picking a suggestion from the list."
      );
      return;
    }

    setFromLoc(resolvedFrom);
    setToLoc(resolvedTo);

    runSearchWithCoords(resolvedFrom, resolvedTo);
  };

  const handleModeSelection = (mode) => {
    setSelectedMode(mode);
    setTransitRoutes([]);
    mapNavigation(mode);
  };

  const handleSelectTransitRoute = (route) => {
    const renderer = rendererRef.current || directionsRenderer;
    if (!renderer) return;
    renderer.setRouteIndex(route.routeIndex);
    setSelectedRouteIdx(route.routeIndex);
    setDistance(route.distance);
    setResults((prev) => ({
      ...prev,
      [selectedMode]: {
        ...prev[selectedMode],
        cost: route.cost,
        time: route.time,
        serviceName: route.serviceName
      }
    }));
  };

  const fastestOption = () => {
    const fastest = Object.entries(results).sort((a, b) => a[1].time - b[1].time)[0][0];
    handleModeSelection(fastest);
  };

  const getUberLink = () => {
    if (!fromLoc || !toLoc) return "#";
    return `https://m.uber.com/ul/?action=setPickup&pickup[latitude]=${fromLoc.lat()}&pickup[longitude]=${fromLoc.lng()}&dropoff[latitude]=${toLoc.lat()}&dropoff[longitude]=${toLoc.lng()}`;
  };

  const getOlaLink = () => {
    if (!fromLoc || !toLoc) return "https://book.olacabs.com";
    return `https://book.olacabs.com/?pickup_lat=${fromLoc.lat()}&pickup_lng=${fromLoc.lng()}&drop_lat=${toLoc.lat()}&drop_lng=${toLoc.lng()}`;
  };

  const getRapidoLink = () => "https://www.rapido.bike/";

  return (
    <div className="plan-dashboard">
      <div className="plan-header-nav">
        <button onClick={() => navigate(-1)} className="back-arrow">←</button>
        <h3 className="plan-nav-title">{t("plan_journey")}</h3>
        <div className="header-spacer"></div>
      </div>

      <div className="plan-main-container">
        {/* LEFT COLUMN: ROUTE DETAILS + SMART BUDGET GUIDE BELOW IT */}
        <div className={`plan-left-column ${searched || isSearching ? "has-results" : ""}`}>
          <div className={`plan-sidebar ${searched || isSearching ? "searched" : "compact"}`}>
            <div className="plan-card">
              <div className="search-header">
                <h3>{t("route_details")}</h3>
                <div className="input-group">
                  <div className="source-input-row">
                    <input
                      ref={fromRef}
                      placeholder={t("enter_source")}
                      className="plan-input"
                      onChange={() => {
                        if (fromCacheRef.current.label !== fromRef.current?.value?.trim()) {
                          fromCacheRef.current.loc = null;
                        }
                      }}
                    />
                    <button
                      type="button"
                      className="gps-fill-btn"
                      onClick={useCurrentGpsForSource}
                      title="Use current GPS location"
                    >
                      <MdMyLocation size={18} />
                    </button>
                  </div>
                  <input
                    ref={toRef}
                    placeholder={t("enter_destination")}
                    className="plan-input"
                    onChange={() => {
                      if (toCacheRef.current.label !== toRef.current?.value?.trim()) {
                        toCacheRef.current.loc = null;
                      }
                    }}
                  />
                </div>
                <button className={`search-btn ${isSearching ? "loading" : ""}`} onClick={searchJourney} disabled={isSearching}>
                  {isSearching ? <span className="btn-loader-text">Analyzing...</span> : (t("search_journey") || "Search Journey")}
                </button>
              </div>
            </div>
          </div>

          {searched && selectedMode && results[selectedMode] && (() => {
            const travelBaseCost = results[selectedMode].cost || 0;
            const travelTime = results[selectedMode].time || 0;
            const isVehicleBased = selectedMode === "Cab" || selectedMode === "Taxi";
            const travelMultiplier = isVehicleBased ? Math.ceil(numTravelers / 4) : numTravelers;
            const totalLevelCost = travelBaseCost * travelMultiplier;

            let mealRate = travelTime > 180 ? 600 : travelTime > 90 ? 350 : travelTime > 30 ? 180 : 50;
            const totalFoodCost = mealRate * numTravelers;
            const contingency = Math.ceil((totalLevelCost + totalFoodCost) * 0.1);
            const totalBudget = totalLevelCost + totalFoodCost + contingency;

            return (
              <div className="budget-estimator-card premium-glass left-budget-card">
                <div className="budget-header">
                  <div className="header-left">
                    <span className="budget-glow-icon">💰</span>
                    <div className="budget-title-group">
                      <h4>Smart Budget Guide</h4>
                      <span className="duration-pill">{Math.ceil(travelTime)} min journey</span>
                    </div>
                  </div>
                  <div className="traveler-stepper">
                    <button onClick={() => setNumTravelers(Math.max(1, numTravelers - 1))}>−</button>
                    <span className="count-num">{numTravelers}</span>
                    <button onClick={() => setNumTravelers(numTravelers + 1)}>+</button>
                  </div>
                </div>
                <div className="budget-main-grid">
                  <div className="budget-item-v2">
                    <span className="item-label">Travel</span>
                    <span className="item-price">₹{totalLevelCost}</span>
                  </div>
                  <div className="budget-item-v2">
                    <span className="item-label">Food</span>
                    <span className="item-price">₹{totalFoodCost}</span>
                  </div>
                  <div className="budget-item-v2">
                    <span className="item-label">Safety</span>
                    <span className="item-price">₹{contingency}</span>
                  </div>
                </div>
                <div className="budget-footer-total">
                  <span className="grand-total-label">Total Estimate</span>
                  <span className="final-amount">₹{totalBudget}</span>
                </div>
              </div>
            );
          })()}
        </div>

        {/* MIDDLE COLUMN: TRANSPORT MODES, ALERTS, FARES & PLACES ON THE WAY */}
        {searched && (
          <div className="results-sidebar expanded">
            <div className="plan-card">
              <div className="results-scroll-area">
                <button className="fastest-btn" onClick={fastestOption}>⚡ {t("fastest_option")}</button>

                {/* MUMBAI PEAK CROWD / AUTO ZONE / NIGHT FARE ALERTS */}
                <div className="mumbai-transit-alerts">
                  {isPeakRushHour && (
                    <div className="transit-alert-banner rush">
                      <MdWarningAmber size={18} />
                      <span>
                        <strong>Peak Rush Hour (8:30–11 AM / 5:30–8:30 PM):</strong> Expect heavy crowds on Western & Central Local trains. Consider First Class, AC Local, or Metro.
                      </span>
                    </div>
                  )}

                  {isSouthMumbaiZone ? (
                    <div className="transit-alert-banner zone">
                      <MdInfoOutline size={18} />
                      <span>
                        <strong>South Mumbai Zone:</strong> Auto-rickshaws are not allowed south of Bandra/Sion. Use Kaali-Peeli Taxis (min ₹28), BEST Buses, or Metro/Rail.
                      </span>
                    </div>
                  ) : (
                    <div className="transit-alert-banner suburb">
                      <MdInfoOutline size={18} />
                      <span>
                        <strong>Suburban Auto Estimate:</strong> ~₹{autoFare(distance, nightFare)} (min ₹23 / 1.5 km) available in this zone.
                      </span>
                    </div>
                  )}
                </div>

                <div className="transport-scroll">
                  {Object.keys(results).map((mode) => (
                    <div
                      key={mode}
                      className={`transport-card ${selectedMode === mode ? "active" : ""}`}
                      onClick={() => handleModeSelection(mode)}
                    >
                      {t(mode.toLowerCase()) || mode}
                    </div>
                  ))}
                </div>

                {selectedMode === "Train" && (
                  <div className="transit-assistant-box">
                    <div className="assistant-row-head">
                      <span>🚆 Local Train Class</span>
                      <span className="coach-tip-pill">Ladies & 1st Class near front/mid</span>
                    </div>
                    <div className="train-class-pills">
                      <button
                        type="button"
                        className={`class-pill ${trainClass === "second" ? "active" : ""}`}
                        onClick={() => setTrainClass("second")}
                      >
                        Second Class
                      </button>
                      <button
                        type="button"
                        className={`class-pill ${trainClass === "first" ? "active" : ""}`}
                        onClick={() => setTrainClass("first")}
                      >
                        First Class
                      </button>
                      <button
                        type="button"
                        className={`class-pill ${trainClass === "ac" ? "active" : ""}`}
                        onClick={() => setTrainClass("ac")}
                      >
                        AC Local
                      </button>
                    </div>
                  </div>
                )}

                {(selectedMode === "Taxi" || selectedMode === "Cab") && (
                  <div className="transit-assistant-box">
                    <div className="night-fare-row">
                      <label className="night-toggle-label">
                        <input
                          type="checkbox"
                          checked={nightFare}
                          onChange={(e) => setNightFare(e.target.checked)}
                        />
                        <MdNightlight size={16} />
                        <span>Night Fare (12 AM – 5 AM, +25%)</span>
                      </label>
                      <button
                        type="button"
                        className="cheat-sheet-btn"
                        onClick={() => setShowFareSheet((s) => !s)}
                      >
                        {showFareSheet ? "Hide Tariff" : "Meter Card"}
                      </button>
                    </div>
                    {showFareSheet && (
                      <div className="meter-cheat-sheet">
                        <div>🚕 <strong>Kaali-Peeli Taxi:</strong> ₹28 first 1.5 km · ₹18.66/km after</div>
                        <div>🛺 <strong>Suburban Auto:</strong> ₹23 first 1.5 km · ₹15.33/km after</div>
                        <div>🌙 <strong>Night (12–5 AM):</strong> +25% on meter reading</div>
                      </div>
                    )}
                  </div>
                )}

                <div className="result-list">
                  {Object.entries(results)
                    .filter(([m]) => !selectedMode || m === selectedMode)
                    .map(([mode, d]) => (
                      <div
                        key={mode}
                        className={`result-card ${selectedMode === mode ? "selected-highlight" : ""}`}
                        onClick={() => handleModeSelection(mode)}
                      >
                        <div className="result-main">
                          <h4>{t(mode.toLowerCase()) || mode}</h4>
                          <span className="price">₹{d.cost}</span>
                        </div>
                        <div className="result-meta">
                          <span>{distance.toFixed(2)} km</span>
                          <span>{Math.ceil(d.time)} min</span>
                        </div>

                        {mode === "Cab" && selectedMode === "Cab" && (
                          <div className="cab-action-buttons">
                            <a className="book-uber-btn" href={getUberLink()} target="_blank" rel="noopener noreferrer">Book Uber</a>
                            <a className="book-ola-btn" href={getOlaLink()} target="_blank" rel="noopener noreferrer">Ola Cabs</a>
                          </div>
                        )}
                        {mode === "Taxi" && selectedMode === "Taxi" && (
                          <div className="cab-action-buttons">
                            <a className="book-rapido-btn" href={getRapidoLink()} target="_blank" rel="noopener noreferrer">Rapido Bike</a>
                          </div>
                        )}
                      </div>
                    ))}

                  {(selectedMode === "Train" || selectedMode === "Metro") && transitFallbackNote && (
                    <div className="transit-alert-banner zone">{transitFallbackNote}</div>
                  )}

                  {(selectedMode === "Train" || selectedMode === "Metro") && transitRoutes.length > 0 && (
                    <div className="transit-options-list">
                      <h4 className="options-title">
                        {selectedMode === "Metro" ? "Available Metro Routes" : "Available Train Routes"}
                      </h4>
                      {transitRoutes.map((route, i) => {
                        const lineMeta = detectLineBadge(route.serviceName);
                        const isActiveRoute = selectedRouteIdx === route.routeIndex;
                        return (
                          <div
                            key={i}
                            className={`transit-route-card ${isActiveRoute ? "active-route" : ""}`}
                            onClick={() => handleSelectTransitRoute(route)}
                            style={{ cursor: "pointer" }}
                          >
                            <div className="route-header">
                              <div className="route-name-wrapper">
                                {route.isMetro ? <MdDirectionsSubway /> : <MdTrain />}
                                <span className="route-name">{route.serviceName}</span>
                                <span
                                  className="line-color-badge"
                                  style={{ background: lineMeta.color }}
                                >
                                  {lineMeta.label}
                                </span>
                              </div>
                              <span className="route-price">₹{route.cost}</span>
                            </div>
                            <p className="route-path">{route.instructions}</p>
                          </div>
                        );
                      })}
                    </div>
                  )}

                  {mustVisitPlaces.length > 0 && (
                    <div className="must-visit-section">
                      <h4 className="must-visit-title">✨ Places to Visit On The Way (Tap to preview on map)</h4>
                      <div className="must-visit-scroll">
                        {mustVisitPlaces.map((place, idx) => (
                          <div
                            key={idx}
                            className={`must-visit-card ${selectedWayIdx === idx ? "way-selected" : ""}`}
                            onClick={() => focusWayPlaceOnMap(place, idx)}
                          >
                            {place.photos && place.photos.length > 0 ? (
                              <img src={place.photos[0].getUrl({ maxWidth: 200, maxHeight: 150 })} alt={place.name} className="must-visit-img" />
                            ) : (
                              <div className="must-visit-img-placeholder">🗺️</div>
                            )}
                            <div className="must-visit-info">
                              <span className="must-visit-name">{place.name}</span>
                              <span className="must-visit-rating">⭐ {place.rating || "New"}</span>
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        <div className="plan-map-view">
          <div className="map-card-wrapper pos-relative">
            {isSearching && (
              <div className="radar-overlay">
                <div className="radar-ring"></div>
                <div className="radar-ring delay"></div>
                <p className="radar-text">Analyzing satellite & traffic data...</p>
              </div>
            )}
            <div ref={mapRef} className="map-container"></div>
          </div>
        </div>
      </div>
    </div>
  );
}
