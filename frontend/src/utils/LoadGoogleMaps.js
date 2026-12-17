let googleMapsPromise = null;

/**
 * Loads the Google Maps JavaScript SDK once using the environment variable
 * `VITE_GOOGLE_MAPS_KEY` and resolves with `window.google`.
 */
export function loadGoogleMaps() {
  if (typeof window !== "undefined" && window.google?.maps?.places && window.google?.maps?.geometry) {
    return Promise.resolve(window.google);
  }

  if (googleMapsPromise) {
    return googleMapsPromise;
  }

  const apiKey = import.meta.env.VITE_GOOGLE_MAPS_KEY;
  if (!apiKey) {
    return Promise.reject(
      new Error("Missing VITE_GOOGLE_MAPS_KEY in frontend/.env")
    );
  }

  googleMapsPromise = new Promise((resolve, reject) => {
    const existingScript = document.querySelector('script[data-localsathi-gmaps="true"]');
    if (existingScript) {
      existingScript.addEventListener("load", () => resolve(window.google));
      existingScript.addEventListener("error", (err) => {
        googleMapsPromise = null;
        reject(err);
      });
      return;
    }

    const script = document.createElement("script");
    script.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(
      apiKey
    )}&libraries=places,geometry`;
    script.async = true;
    script.defer = true;
    script.dataset.localsathiGmaps = "true";

    script.onload = () => {
      if (window.google?.maps) {
        resolve(window.google);
      } else {
        googleMapsPromise = null;
        reject(new Error("Google Maps SDK loaded without window.google.maps"));
      }
    };

    script.onerror = (err) => {
      googleMapsPromise = null;
      reject(err);
    };

    document.head.appendChild(script);
  });

  return googleMapsPromise;
}
