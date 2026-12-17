import React from "react";
import { NavLink, Link, useLocation } from "react-router-dom";
import {
  MdHome,
  MdExplore,
  MdDirections,
  MdLocationCity,
  MdHealthAndSafety,
  MdLightbulb,
  MdHistory,
  MdAttachMoney,
  MdSettings,
  MdPerson,
  MdLogout
} from "react-icons/md";
import { useLanguage } from "../context/LanguageContext";
import logo from "../assets/logo.png";
import "./AppNav.css";

const AUTH_ROUTES = ["/login", "/signup", "/forgot"];

export default function AppNav() {
  const location = useLocation();
  const { t } = useLanguage();

  const path = location.pathname;
  const isAuthRoute =
    AUTH_ROUTES.includes(path) || path.startsWith("/reset-password");

  if (isAuthRoute) return null;

  const isHomePage = path === "/" || path === "/home";
  const isLoggedIn = Boolean(localStorage.getItem("token"));

  const handleLogout = () => {
    localStorage.clear();
    window.location.href = "/login";
  };

  return (
    <>
      {/* Full-Width Inner Top Navbar (Home renders its own hero header) */}
      {!isHomePage && (
        <header className="ls-top-nav">
          <div className="ls-top-nav-inner">
            {/* TOP-LEFT: LOGO + TITLE */}
            <Link to="/home" className="ls-nav-brand">
              <img src={logo} alt="LocalSathi" className="ls-nav-logo" />
              <span>
                Local<strong>Sathi</strong>
              </span>
            </Link>

            {/* CENTER: EVENLY FILLED NAVBAR */}
            <nav className="ls-main-nav" aria-label="Primary navigation">
              <NavLink to="/nearby" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdExplore size={16} /> <span>{t("nearby_places") || "Nearby Places"}</span>
              </NavLink>
              <NavLink to="/plan" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdDirections size={16} /> <span>{t("plan_journey") || "Plan Journey"}</span>
              </NavLink>
              <NavLink to="/city" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdLocationCity size={16} /> <span>{t("city_guide") || "City Guide"}</span>
              </NavLink>
              <NavLink to="/suggestion" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdLightbulb size={16} /> <span>{t("suggestion") || "Suggestions"}</span>
              </NavLink>
              <NavLink to="/expense" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdAttachMoney size={16} /> <span>Budget</span>
              </NavLink>
              <NavLink to="/trips" className={({ isActive }) => `ls-nav-pill ${isActive ? "active" : ""}`}>
                <MdHistory size={16} /> <span>Trips</span>
              </NavLink>
              <NavLink to="/helpline" className={({ isActive }) => `ls-nav-pill sos-pill ${isActive ? "active" : ""}`}>
                <MdHealthAndSafety size={16} /> <span>SOS</span>
              </NavLink>
            </nav>

            {/* TOP-RIGHT: PROFILE, SETTINGS & LOGOUT */}
            <div className="ls-nav-right">
              <Link to="/profile" className="ls-nav-icon-btn" title={t("profile") || "Profile"}>
                <MdPerson size={20} />
              </Link>
              <Link to="/setting" className="ls-nav-icon-btn" title={t("settings") || "Settings"}>
                <MdSettings size={20} />
              </Link>
              {isLoggedIn ? (
                <button
                  type="button"
                  className="ls-nav-icon-btn logout"
                  onClick={handleLogout}
                  title={t("logout") || "Logout"}
                >
                  <MdLogout size={19} />
                </button>
              ) : (
                <Link to="/login" className="ls-nav-login-pill">
                  {t("login") || "Login"}
                </Link>
              )}
            </div>
          </div>
        </header>
      )}

      {/* Persistent Mobile 5-Tab Bottom Navigation Bar */}
      <nav className="ls-bottom-nav" aria-label="Mobile navigation">
        <NavLink to="/home" className={({ isActive }) => `ls-bottom-tab ${isActive || path === "/" ? "active" : ""}`}>
          <MdHome size={22} />
          <span>Home</span>
        </NavLink>
        <NavLink to="/nearby" className={({ isActive }) => `ls-bottom-tab ${isActive ? "active" : ""}`}>
          <MdExplore size={22} />
          <span>Nearby</span>
        </NavLink>
        <NavLink to="/plan" className={({ isActive }) => `ls-bottom-tab ${isActive ? "active" : ""}`}>
          <MdDirections size={22} />
          <span>Plan</span>
        </NavLink>
        <NavLink to="/city" className={({ isActive }) => `ls-bottom-tab ${isActive ? "active" : ""}`}>
          <MdLocationCity size={22} />
          <span>Guide</span>
        </NavLink>
        <NavLink to="/helpline" className={({ isActive }) => `ls-bottom-tab sos-tab ${isActive ? "active" : ""}`}>
          <MdHealthAndSafety size={22} />
          <span>SOS</span>
        </NavLink>
      </nav>
    </>
  );
}
