import { useState, useEffect, useRef } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import Footer from "../components/Footer";
import LocalsathiBot from "../components/LocalsathiBot";
import {
  MdSearch,
  MdDirections,
  MdLocationCity,
  MdWbSunny,
  MdTrain,
  MdWaves,
  MdHealthAndSafety,
  MdExplore,
  MdLightbulb,
  MdAttachMoney,
  MdHistory,
  MdSettings,
  MdLogout,
  MdAutoAwesome
} from "react-icons/md";
import "../styles/home.css";

import logo from "../assets/logo.png";
import bgImage from "../assets/bg.jpg";
import nearbyImg from "../assets/nearby.svg";
import planImg from "../assets/plan.svg";
import cityImg from "../assets/city.svg";
import suggestionImg from "../assets/suggestion.svg";

import { useLanguage } from "../context/LanguageContext";

export default function Home() {
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [profileOpen, setProfileOpen] = useState(false);
  const [aboutOpen, setAboutOpen] = useState(false);
  const [quickQuery, setQuickQuery] = useState("");
  const [weather, setWeather] = useState({ temp: 29, label: "Coastal Breeze" });

  const [userName, setUserName] = useState("User");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [avatar, setAvatar] = useState("");
  const [title, setTitle] = useState("");
  const [feedbacks, setFeedbacks] = useState([]);
  const [mousePos, setMousePos] = useState({ x: window.innerWidth / 2, y: window.innerHeight / 2 });

  const sliderRef = useRef(null);
  const isLoggedIn = Boolean(localStorage.getItem("token"));

  useEffect(() => {
    const fetchUserData = async () => {
      const userId = localStorage.getItem("userId");
      const token = localStorage.getItem("token");

      const name = localStorage.getItem("userName") || "User";
      const gender = localStorage.getItem("userGender")?.toLowerCase();

      setUserName(name);
      if (gender === "male") setTitle("Mr. ");
      else if (gender === "female") setTitle("Ms. ");

      let finalEmail = localStorage.getItem("userEmail") || "";
      let finalPhone = localStorage.getItem("userPhone") || "";

      if (userId && token) {
        try {
          const res = await fetch(`${import.meta.env.VITE_API_URL || "http://localhost:5000"}/api/auth/profile/${userId}`, {
            method: "GET",
            headers: {
              Authorization: `Bearer ${token}`,
              "Content-Type": "application/json"
            }
          });

          if (res.ok) {
            const data = await res.json();
            if (data.email) finalEmail = data.email;
            if (data.phone) finalPhone = data.phone;
            if (data.avatar) setAvatar(data.avatar);

            localStorage.setItem("userEmail", finalEmail);
            localStorage.setItem("userPhone", finalPhone);
          }
        } catch (err) {
          console.error("Failed to sync profile fast-fetch in Home page", err);
        }
      }

      setEmail(finalEmail);
      setPhone(finalPhone);
    };

    const fetchFeedbacks = async () => {
      try {
        const res = await fetch((import.meta.env.VITE_API_URL || "http://localhost:5000") + "/api/feedback");
        if (res.ok) setFeedbacks(await res.json());
      } catch (err) {
        console.error("Failed to fetch feedback", err);
      }
    };

    const fetchWeather = async () => {
      try {
        const res = await fetch(
          "https://api.open-meteo.com/v1/forecast?latitude=19.076&longitude=72.8777&current=temperature_2m,weather_code"
        );
        if (!res.ok) return;
        const data = await res.json();
        const temp = Math.round(data?.current?.temperature_2m);
        const code = data?.current?.weather_code ?? 0;
        let label = "Clear Skies";
        if (code >= 51 && code <= 67) label = "Light Rain";
        else if (code >= 80) label = "Monsoon Showers";
        else if (code >= 1 && code <= 3) label = "Partly Cloudy";
        if (!Number.isNaN(temp)) setWeather({ temp, label });
      } catch {
        // Fallback silently to default Mumbai coastal weather
      }
    };

    fetchUserData();
    fetchFeedbacks();
    fetchWeather();
  }, []);

  // AUTO SCROLL LOGIC: Scroll every 5 seconds
  useEffect(() => {
    if (feedbacks.length === 0) return;

    const interval = setInterval(() => {
      if (sliderRef.current) {
        const { scrollLeft, scrollWidth, clientWidth } = sliderRef.current;
        const cardWidth = 350 + 25;

        if (scrollLeft + clientWidth >= scrollWidth - 10) {
          sliderRef.current.scrollTo({ left: 0, behavior: "smooth" });
        } else {
          sliderRef.current.scrollBy({ left: cardWidth, behavior: "smooth" });
        }
      }
    }, 5000);

    return () => clearInterval(interval);
  }, [feedbacks]);

  const initial = userName.charAt(0).toUpperCase();

  const handleMouseMove = (e) => {
    setMousePos({ x: e.clientX, y: e.clientY });
  };

  const handleLogout = () => {
    localStorage.clear();
    window.location.href = "/login";
  };

  const getMumbaiPulse = () => {
    const now = new Date();
    const hour = now.getHours();
    const mins = now.getMinutes();
    const timeVal = hour + mins / 60;
    const month = now.getMonth() + 1;

    const isPeakTrain =
      (timeVal >= 8.5 && timeVal <= 11) || (timeVal >= 17.5 && timeVal <= 20.5);
    const isNightFare = hour < 5;
    const isMonsoonSeason = month >= 6 && month <= 9;

    let vibe = "Great for Heritage & Fort Walks";
    if (hour >= 11 && hour < 16) vibe = "Ideal for Museums, Cafes & Malls";
    else if (hour >= 16 && hour < 19.5) vibe = "Golden Hour: Marine Drive & Carter Rd";
    else if (hour >= 19.5 || hour < 5) vibe = "Evening Promenade & Nightlife";

    return {
      vibe,
      trainStatus: isPeakTrain ? "Peak Rush (Prefer AC / Metro)" : "Moderate Local Crowd",
      isPeakTrain,
      tideAlert: isMonsoonSeason
        ? "Monsoon: Check High-Tide Alerts"
        : isNightFare
        ? "Night Fare Active (+25% Taxi/Auto)"
        : "Coastal Sea Breeze: Pleasant"
    };
  };

  const pulse = getMumbaiPulse();

  const handleQuickPlan = (e) => {
    e.preventDefault();
    const q = quickQuery.trim();
    if (!q) return;
    navigate("/plan", { state: { toQuery: q } });
  };

  const handleQuickExplore = () => {
    const q = quickQuery.trim();
    navigate("/city", { state: { searchQuery: q } });
  };

  return (
    <>
      <div
        className="home-wrapper"
        onMouseMove={handleMouseMove}
        style={{
          "--bg-image": `url(${bgImage})`,
          "--mouse-x": `${mousePos.x}px`,
          "--mouse-y": `${mousePos.y}px`
        }}
      >
        <div className="bg-overlay"></div>

        {/* FULL-WIDTH HEADER: LOGO TOP-LEFT | EVENLY FILLED NAV BAR | SETTINGS, LOGOUT & PROFILE RIGHT */}
        <header className="home-header">
          {/* TOP-LEFT: LOGO + TITLE */}
          <div className="home-left-brand" style={{ position: "relative" }}>
            <div
              className="brand-wrapper"
              onClick={() => setAboutOpen(true)}
              style={{ cursor: "pointer" }}
            >
              <img src={logo} alt="logo" className="brand-logo" />
              <h1 className="app-title">
                <span className="brand-light">Local</span>
                <span className="brand-bold">Sathi</span>
              </h1>
            </div>

            {aboutOpen && (
              <div
                style={{ position: "fixed", inset: 0, zIndex: 1999 }}
                onClick={(e) => {
                  e.stopPropagation();
                  setAboutOpen(false);
                }}
              />
            )}

            {aboutOpen && (
              <div className="about-card-popup" onClick={(e) => e.stopPropagation()}>
                <div className="about-card-header">
                  <div className="about-icon-bounce">
                    <img src={logo} alt="LocalSathi" className="about-card-logo" />
                  </div>
                  <h3>
                    Discover <span style={{ color: "#FFD700" }}>LocalSathi</span>
                  </h3>
                </div>
                <p className="about-text">
                  Your ultimate local companion. Designed to make city exploration effortless, planning your journey seamless, and discovering nearby hidden gems magical.
                </p>
                <div className="about-stats">
                  <div className="stat">
                    <span className="stat-icon">👥</span>
                    <strong>10K+</strong>
                    <span>Users</span>
                  </div>
                  <div className="stat">
                    <span className="stat-icon">🏙️</span>
                    <strong>50+</strong>
                    <span>Cities</span>
                  </div>
                  <div className="stat">
                    <span className="stat-icon">⭐</span>
                    <strong>4.8</strong>
                    <span>Rating</span>
                  </div>
                </div>
                <button className="about-close-btn" onClick={() => setAboutOpen(false)}>
                  Start Exploring
                </button>
              </div>
            )}
          </div>

          {/* CENTER: FULL EVENLY-DISTRIBUTED NAVBAR */}
          <nav className="home-main-nav" aria-label="Primary navigation">
            <NavLink to="/nearby" className="home-nav-pill">
              <MdExplore size={16} /> <span>{t("nearby_places") || "Nearby Places"}</span>
            </NavLink>
            <NavLink to="/plan" className="home-nav-pill">
              <MdDirections size={16} /> <span>{t("plan_journey") || "Plan Journey"}</span>
            </NavLink>
            <NavLink to="/city" className="home-nav-pill">
              <MdLocationCity size={16} /> <span>{t("city_guide") || "City Guide"}</span>
            </NavLink>
            <NavLink to="/suggestion" className="home-nav-pill">
              <MdLightbulb size={16} /> <span>{t("suggestion") || "Suggestions"}</span>
            </NavLink>
            <NavLink to="/expense" className="home-nav-pill">
              <MdAttachMoney size={16} /> <span>Budget</span>
            </NavLink>
            <NavLink to="/trips" className="home-nav-pill">
              <MdHistory size={16} /> <span>Trips</span>
            </NavLink>
            <NavLink to="/helpline" className="home-nav-pill sos">
              <MdHealthAndSafety size={16} /> <span>SOS</span>
            </NavLink>
          </nav>

          {/* TOP-RIGHT: SETTINGS, LOGOUT & PROFILE */}
          <div className="home-utility-actions" style={{ position: "relative" }}>
            <Link to="/setting" className="home-util-btn" title={t("settings") || "Settings"}>
              <MdSettings size={20} />
            </Link>

            {isLoggedIn ? (
              <button
                type="button"
                className="home-util-btn logout"
                onClick={handleLogout}
                title={t("logout") || "Logout"}
              >
                <MdLogout size={20} />
              </button>
            ) : (
              <Link to="/login" className="home-login-pill">
                {t("login") || "Login"}
              </Link>
            )}

            <div
              className="profile-icon"
              onClick={() => setProfileOpen(true)}
              style={{
                backgroundImage: avatar ? `url(${avatar})` : "none",
                backgroundSize: "cover",
                backgroundPosition: "center",
                color: avatar ? "transparent" : "inherit"
              }}
              title="Account & Profile"
            >
              {!avatar && initial}
            </div>

            {profileOpen && (
              <div
                style={{ position: "fixed", inset: 0, zIndex: 1999 }}
                onClick={(e) => {
                  e.stopPropagation();
                  setProfileOpen(false);
                }}
              />
            )}

            {profileOpen && (
              <div className="profile-card-top" onClick={(e) => e.stopPropagation()}>
                <div style={{ display: "flex", justifyContent: "center", marginBottom: "8px" }}>
                  {avatar ? (
                    <img
                      src={avatar}
                      alt="Profile"
                      style={{ width: 64, height: 64, borderRadius: "50%", objectFit: "cover", border: "2px solid #3b82f6" }}
                    />
                  ) : (
                    <div
                      style={{
                        width: 64,
                        height: 64,
                        borderRadius: "50%",
                        background: "linear-gradient(135deg, #3b82f6, #8b5cf6)",
                        color: "white",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        fontSize: "28px",
                        fontWeight: "bold",
                        border: "2px solid rgba(255,255,255,0.2)",
                        boxShadow: "0 4px 10px rgba(0,0,0,0.3)"
                      }}
                    >
                      {initial}
                    </div>
                  )}
                </div>

                <div className="profile-field">
                  <span>{t("full_name")}:</span>
                  <div className="profile-value">{userName}</div>
                </div>
                <div className="profile-field">
                  <span>{t("email_address")}:</span>
                  <div className="profile-value">{email || t("not_provided")}</div>
                </div>
                <div className="profile-field">
                  <span>{t("phone_number")}:</span>
                  <div className="profile-value">{phone || t("not_provided")}</div>
                </div>

                <div className="profile-card-links">
                  <Link to="/profile" className="profile-view-btn" onClick={() => setProfileOpen(false)}>
                    {t("view_profile")}
                  </Link>
                  <div className="profile-sub-links">
                    <Link to="/setting" onClick={() => setProfileOpen(false)}>
                      {t("settings") || "Settings"}
                    </Link>
                    <Link to="/feedback" onClick={() => setProfileOpen(false)}>
                      {t("feedback") || "Feedback"}
                    </Link>
                    <Link to="/contact" onClick={() => setProfileOpen(false)}>
                      {t("contact_us") || "Contact"}
                    </Link>
                  </div>
                  {isLoggedIn && (
                    <button type="button" className="profile-logout-btn" onClick={handleLogout}>
                      <MdLogout size={16} /> {t("logout") || "Logout"}
                    </button>
                  )}
                </div>
              </div>
            )}
          </div>
        </header>

        <div className="home-main-content">
          {/* CLEAN 2-COLUMN HERO: LEFT (GREETING + SEARCH + 2x2 FEATURE CARDS) | RIGHT (MUMBAI LIVE PULSE CARD) */}
          <div className="home-hero-grid">
            <div className="home-hero-left">
              <section className="welcome-section">
                <h2 className="welcome-text">
                  {t("welcome")} {title}{userName}
                </h2>
                <p className="welcome-subtitle">
                  Explore Mumbai routes, local transit fares, nearby spots & coastal alerts in one place.
                </p>
              </section>

              <section className="home-quick-search-card">
                <form className="quick-search-form" onSubmit={handleQuickPlan}>
                  <div className="quick-search-input-wrap">
                    <MdSearch className="quick-search-icon" size={22} />
                    <input
                      type="text"
                      className="quick-search-input"
                      placeholder="Where in Mumbai? (e.g., Marine Drive, Gateway of India, Juhu...)"
                      value={quickQuery}
                      onChange={(e) => setQuickQuery(e.target.value)}
                    />
                  </div>
                  <div className="quick-search-actions">
                    <button type="submit" className="quick-plan-btn">
                      <MdDirections size={18} /> Plan Route
                    </button>
                    <button type="button" className="quick-guide-btn" onClick={handleQuickExplore}>
                      <MdLocationCity size={18} /> Explore Guide
                    </button>
                  </div>
                </form>
                <div className="quick-chips-row">
                  {["Gateway of India", "Marine Drive", "Juhu Beach", "CSMT", "Bandra Worli Sea Link"].map((spot) => (
                    <button
                      key={spot}
                      type="button"
                      className="quick-spot-chip"
                      onClick={() => navigate("/plan", { state: { toQuery: spot } })}
                    >
                      {spot}
                    </button>
                  ))}
                </div>
              </section>

              <main className="card-grid">
                <Link to="/nearby" className="feature-card">
                  <div className="card-content">
                    <img src={nearbyImg} alt="Nearby" className="card-icon" />
                    <div className="card-text-group">
                      <span className="card-label">{t("nearby_places")}</span>
                      <span className="card-sub">Food, transit, hotels & essentials near you</span>
                    </div>
                  </div>
                </Link>

                <Link to="/plan" className="feature-card">
                  <div className="card-content">
                    <img src={planImg} alt="Plan" className="card-icon" />
                    <div className="card-text-group">
                      <span className="card-label">{t("plan_journey")}</span>
                      <span className="card-sub">Compare Train, Metro, Bus & Taxi fares</span>
                    </div>
                  </div>
                </Link>

                <Link to="/city" className="feature-card">
                  <div className="card-content">
                    <img src={cityImg} alt="City" className="card-icon" />
                    <div className="card-text-group">
                      <span className="card-label">{t("city_guide")}</span>
                      <span className="card-sub">25+ Mumbai landmarks, timings & tides</span>
                    </div>
                  </div>
                </Link>

                <Link to="/suggestion" className="feature-card suggestion-card">
                  <div className="card-content">
                    <img src={suggestionImg} alt="Suggestion" className="card-icon" />
                    <div className="card-text-group">
                      <span className="card-label">{t("suggestion")}</span>
                      <span className="card-sub">Budget-matched picks & community reviews</span>
                    </div>
                  </div>
                </Link>
              </main>
            </div>

            {/* RIGHT CARD: CLEAR & STRUCTURED MUMBAI LIVE PULSE */}
            <aside className="home-pulse-card" aria-label="Mumbai Live Pulse">
              <div className="pulse-card-header">
                <div>
                  <span className="pulse-live-badge">
                    <i className="live-dot" /> LIVE MUMBAI PULSE
                  </span>
                  <h3>City Conditions Right Now</h3>
                </div>
                <div className="pulse-temp-badge">
                  <MdWbSunny size={22} />
                  <span>{weather.temp}°C</span>
                </div>
              </div>

              <div className="pulse-rows-list">
                <div className="pulse-info-row">
                  <div className="pulse-row-icon sun">
                    <MdWbSunny size={20} />
                  </div>
                  <div className="pulse-row-text">
                    <span className="pulse-row-label">Weather</span>
                    <strong>{weather.temp}°C · {weather.label}</strong>
                  </div>
                </div>

                <div className="pulse-info-row">
                  <div className="pulse-row-icon vibe">
                    <MdAutoAwesome size={20} />
                  </div>
                  <div className="pulse-row-text">
                    <span className="pulse-row-label">Best Right Now</span>
                    <strong>{pulse.vibe}</strong>
                  </div>
                </div>

                <div className={`pulse-info-row ${pulse.isPeakTrain ? "alert-row" : ""}`}>
                  <div className="pulse-row-icon train">
                    <MdTrain size={20} />
                  </div>
                  <div className="pulse-row-text">
                    <span className="pulse-row-label">Local Train Status</span>
                    <strong>{pulse.trainStatus}</strong>
                  </div>
                </div>

                <div className="pulse-info-row">
                  <div className="pulse-row-icon wave">
                    <MdWaves size={20} />
                  </div>
                  <div className="pulse-row-text">
                    <span className="pulse-row-label">Coast & Transit Note</span>
                    <strong>{pulse.tideAlert}</strong>
                  </div>
                </div>
              </div>

              <Link to="/helpline" className="pulse-sos-cta">
                <MdHealthAndSafety size={20} />
                <span>SOS Helpline & Safety Hub</span>
              </Link>
            </aside>
          </div>

          {/* FEEDBACK SLIDER */}
          {feedbacks.length > 0 && (
            <section className="feedback-slider-container">
              <h3 className="slider-title">{t("what_users_say")}</h3>
              <div className="feedback-slider-wrapper" ref={sliderRef}>
                <div className="feedback-slider">
                  {feedbacks.map((fb, idx) => (
                    <div key={idx} className="feedback-slide">
                      <div className="fb-header">
                        <div className="fb-avatar">
                          {fb.userName ? fb.userName.charAt(0).toUpperCase() : "U"}
                        </div>
                        <div className="fb-name">
                          <h4>{fb.userName || "Anonymous"}</h4>
                          <div className="fb-rating">
                            {"★".repeat(fb.rating || 0)}
                            {"☆".repeat(Math.max(0, 5 - (fb.rating || 0)))}
                          </div>
                        </div>
                      </div>
                      <p className="fb-comment">
                        "{fb.suggestion || fb.problem || t("great_experience")}"
                      </p>
                    </div>
                  ))}

                  <div className="feedback-slide more-slide-btn">
                    <Link to="/feedback" className="leave-fb-btn">
                      {t("share_experience")}
                    </Link>
                  </div>
                </div>
              </div>
            </section>
          )}
        </div>
      </div>

      <Footer />
      <LocalsathiBot />
    </>
  );
}
