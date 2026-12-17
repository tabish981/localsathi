import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  MdPhoneInTalk,
  MdShareLocation,
  MdLocalPolice,
  MdLocalHospital,
  MdTrain,
  MdShield,
  MdWarningAmber,
  MdCheckCircle,
  MdArrowBack
} from "react-icons/md";
import { FaWhatsapp } from "react-icons/fa";
import "../styles/helpline.css";

const EMERGENCY_CONTACTS = [
  {
    id: "all",
    title: "All-in-One Emergency",
    number: "112",
    desc: "Police, Fire & Medical (National SOS)",
    accent: "#ef4444"
  },
  {
    id: "police",
    title: "Mumbai Police",
    number: "100",
    desc: "Immediate law enforcement assistance",
    accent: "#3b82f6"
  },
  {
    id: "ambulance",
    title: "Ambulance / Medical",
    number: "108",
    desc: "24/7 emergency medical response",
    accent: "#10b981"
  },
  {
    id: "women",
    title: "Women Safety Helpline",
    number: "1091",
    desc: "Dedicated women safety & distress support",
    accent: "#ec4899"
  },
  {
    id: "railway",
    title: "Railway Helpline",
    number: "139",
    desc: "Local & long-distance train security/help",
    accent: "#f59e0b"
  },
  {
    id: "tourism",
    title: "Tourism Helpline",
    number: "1800-123-456",
    desc: "Tourist assistance & verified local info",
    accent: "#8b5cf6"
  }
];

const SCAM_SHIELD_TIPS = [
  {
    title: "Kaali-Peeli Taxi Meter Rule",
    badge: "Min ₹28 / 1.5 km",
    tip: "Always insist on the digital meter from the start. Avoid flat-rate quotes outside CSMT, Gateway, or Dadar unless using an official prepaid booth."
  },
  {
    title: "Auto-Rickshaw Zone Rule",
    badge: "Suburbs Only (Min ₹23)",
    tip: "Auto-rickshaws are NOT permitted in South Mumbai (south of Bandra/Sion). Use Kaali-Peeli taxis, BEST buses, Metro, or Suburban trains in SoBo."
  },
  {
    title: "Midnight–5 AM Night Fare",
    badge: "+25% Official Surcharge",
    tip: "Between 12:00 AM and 5:00 AM, a 25% surcharge applies over the meter reading. Check the official Mumbai tariff card or book via Uber/Ola."
  },
  {
    title: "Airport Prepaid & App Pickups",
    badge: "Terminal T1 / T2",
    tip: "Use official Prepaid Taxi counters inside the terminal or dedicated Uber/Ola pickup zones—ignore unsolicited drivers approaching at arrivals."
  },
  {
    title: "Peak-Hour Local Train Rush",
    badge: "8:30–11 AM & 5:30–8:30 PM",
    tip: "Keep backpacks worn in front on crowded Western/Central trains, and consider First Class, AC Local, or Metro during peak commuter hours."
  }
];

export default function Helpline() {
  const navigate = useNavigate();
  const [locStatus, setLocStatus] = useState("");
  const [sharing, setSharing] = useState(false);

  const shareLiveLocationWhatsApp = () => {
    if (!navigator.geolocation) {
      setLocStatus("Geolocation is not supported on this device.");
      return;
    }

    setSharing(true);
    setLocStatus("Fetching your GPS coordinates...");

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude, longitude } = pos.coords;
        const mapsUrl = `https://maps.google.com/?q=${latitude},${longitude}`;
        const userName = localStorage.getItem("userName") || "A LocalSathi traveler";
        const msg = `🚨 SOS / Live Location from ${userName} via LocalSathi:\nI am currently here: ${mapsUrl}`;
        setSharing(false);
        setLocStatus("Live location ready! Opening WhatsApp...");
        window.open(`https://wa.me/?text=${encodeURIComponent(msg)}`, "_blank", "noopener,noreferrer");
      },
      () => {
        setSharing(false);
        setLocStatus("Location permission denied. Please enable GPS to share live coordinates.");
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  const findNearestSafetySpot = (query) => {
    navigate(`/nearby?q=${encodeURIComponent(query)}`);
  };

  return (
    <div className="helpline-wrapper">
      <div className="helpline-header">
        <button onClick={() => navigate(-1)} className="helpline-back-btn" aria-label="Go back">
          <MdArrowBack size={24} />
        </button>
        <div className="helpline-title-block">
          <h1>SOS & Mumbai Safety Hub</h1>
          <p>One-tap emergency numbers, live location sharing & street-smart travel tips</p>
        </div>
        <div className="helpline-spacer" />
      </div>

      <div className="helpline-container">
        {/* LIVE SOS & NEAREST HELP BAR */}
        <section className="sos-hero-card">
          <div className="sos-hero-left">
            <div className="sos-badge">
              <MdShareLocation size={18} /> Instant Safety Action
            </div>
            <h2>Share Live GPS Location</h2>
            <p>
              Send your exact Google Maps pin to family or friends via WhatsApp in one tap.
            </p>
            {locStatus && (
              <div className="sos-status-msg">
                <MdCheckCircle size={16} /> <span>{locStatus}</span>
              </div>
            )}
          </div>

          <div className="sos-hero-actions">
            <button
              type="button"
              className="whatsapp-sos-btn"
              onClick={shareLiveLocationWhatsApp}
              disabled={sharing}
            >
              <FaWhatsapp size={20} />
              <span>{sharing ? "Locating..." : "Share Location on WhatsApp"}</span>
            </button>

            <div className="nearest-safety-row">
              <button
                type="button"
                className="safety-spot-btn"
                onClick={() => findNearestSafetySpot("police station")}
              >
                <MdLocalPolice size={18} /> Nearest Police
              </button>
              <button
                type="button"
                className="safety-spot-btn"
                onClick={() => findNearestSafetySpot("hospital emergency")}
              >
                <MdLocalHospital size={18} /> Nearest Hospital
              </button>
              <button
                type="button"
                className="safety-spot-btn"
                onClick={() => findNearestSafetySpot("railway metro station")}
              >
                <MdTrain size={18} /> Nearest Station
              </button>
            </div>
          </div>
        </section>

        {/* ONE-TAP EMERGENCY DIALS */}
        <section className="helpline-section">
          <div className="section-heading">
            <MdPhoneInTalk size={22} />
            <h3>One-Tap Emergency Helplines</h3>
          </div>

          <div className="emergency-grid">
            {EMERGENCY_CONTACTS.map((item) => (
              <a
                key={item.id}
                href={`tel:${item.number}`}
                className="emergency-card"
                style={{ "--card-accent": item.accent }}
              >
                <div className="emergency-card-top">
                  <span className="emergency-title">{item.title}</span>
                  <span className="emergency-number">{item.number}</span>
                </div>
                <p className="emergency-desc">{item.desc}</p>
                <span className="emergency-call-cta">
                  <MdPhoneInTalk size={16} /> Tap to Call
                </span>
              </a>
            ))}
          </div>
        </section>

        {/* MUMBAI STREET-SMART SCAM SHIELD */}
        <section className="helpline-section">
          <div className="section-heading">
            <MdShield size={22} />
            <h3>Mumbai Street-Smart Scam Shield</h3>
          </div>

          <div className="scam-grid">
            {SCAM_SHIELD_TIPS.map((tip, idx) => (
              <div key={idx} className="scam-card">
                <div className="scam-card-header">
                  <MdWarningAmber className="scam-icon" size={20} />
                  <h4>{tip.title}</h4>
                </div>
                <span className="scam-badge">{tip.badge}</span>
                <p>{tip.tip}</p>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
