import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useLanguage } from "../context/LanguageContext";
import { MdDeleteOutline, MdAddCircleOutline, MdArrowBack } from "react-icons/md";
import "../styles/expenseEstimator.css";

const PRESETS = {
  comfort: { stay: 800, food: 400, transport: 200, tickets: 100 },
  premium: { stay: 3000, food: 1100, transport: 600, tickets: 300 }
};

const CATEGORY_META = [
  { key: "stay", label: "Stay", color: "#3b82f6", max: 8000 },
  { key: "food", label: "Food", color: "#f59e0b", max: 3500 },
  { key: "transport", label: "Local Transport", color: "#10b981", max: 2500 },
  { key: "tickets", label: "Entry Tickets", color: "#a855f7", max: 2000 }
];

const STORAGE_KEY = "localsathi_trip_expenses";

const ExpenseEstimator = ({ onClose }) => {
  const [budgetType, setBudgetType] = useState("comfort");
  const [people, setPeople] = useState(1);
  const [days, setDays] = useState(1);
  const [rates, setRates] = useState(PRESETS.comfort);
  const [showSummary, setShowSummary] = useState(false);

  // Actual Expense Logger (Planned vs. Spent)
  const [expenses, setExpenses] = useState(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });
  const [logAmount, setLogAmount] = useState("");
  const [logCategory, setLogCategory] = useState("Food");
  const [logNote, setLogNote] = useState("");

  const navigate = useNavigate();
  const { t } = useLanguage();

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(expenses));
    } catch {
      // Ignore storage quota errors
    }
  }, [expenses]);

  const handleModeSelect = (mode) => {
    setBudgetType(mode);
    setRates(PRESETS[mode]);
  };

  const handleRateChange = (key, val) => {
    setRates((prev) => ({ ...prev, [key]: Number(val) }));
  };

  const handleClose = () => {
    if (onClose) onClose();
    else navigate(-1);
  };

  const handleConfirm = () => {
    localStorage.setItem("userBudget", budgetType);
    if (onClose) {
      navigate("/suggestion", { state: { budgetType, people, days }, replace: true });
      onClose();
    } else {
      navigate("/suggestion", { state: { budgetType, people, days } });
    }
  };

  const handleAddExpense = (e) => {
    e.preventDefault();
    const num = parseFloat(logAmount);
    if (Number.isNaN(num) || num <= 0) return;

    const newItem = {
      id: Date.now(),
      amount: Math.round(num),
      category: logCategory,
      note: logNote.trim() || logCategory,
      time: new Date().toLocaleDateString(undefined, { day: "numeric", month: "short" })
    };
    setExpenses((prev) => [newItem, ...prev]);
    setLogAmount("");
    setLogNote("");
  };

  const removeExpense = (id) => {
    setExpenses((prev) => prev.filter((item) => item.id !== id));
  };

  const dailyPerPerson = rates.stay + rates.food + rates.transport + rates.tickets;
  const totalBudget = people * days * dailyPerPerson;
  const totalSpent = expenses.reduce((sum, item) => sum + item.amount, 0);
  const remainingBudget = totalBudget - totalSpent;
  const spentPct = totalBudget > 0 ? Math.min(100, Math.round((totalSpent / totalBudget) * 100)) : 0;

  const isModal = Boolean(onClose);

  const renderCalculatorContent = () => {
    if (showSummary) {
      return (
        <div className="estimator-card summary-card" onClick={(e) => e.stopPropagation()}>
          <h2 className="estimator-title">{t("trip_summary") || "Trip Summary"}</h2>

          <div className="summary-rows">
            <div className="summary-row">
              <span>{t("budget_mode")}:</span>
              <strong>{budgetType === "premium" ? "Premium 💎" : "Comfort 🎒"}</strong>
            </div>
            <div className="summary-row">
              <span>{t("travelers")}:</span>
              <strong>{people} {t("people") || "Person(s)"}</strong>
            </div>
            <div className="summary-row">
              <span>{t("duration")}:</span>
              <strong>{days} {t("days") || "Day(s)"}</strong>
            </div>

            <hr />

            {CATEGORY_META.map((cat) => (
              <div className="summary-row sub" key={cat.key}>
                <span>{cat.label}:</span>
                <strong>₹{(rates[cat.key] * people * days).toLocaleString()}</strong>
              </div>
            ))}

            <hr />

            <div className="summary-total-row">
              <span>{t("est_budget")}:</span>
              <span>₹{totalBudget.toLocaleString()}</span>
            </div>
          </div>

          <div className="summary-btn-group">
            <button type="button" className="secondary-est-btn" onClick={() => setShowSummary(false)}>
              Edit Breakdown
            </button>
            <button type="button" className="start-btn" onClick={handleConfirm}>
              {onClose ? t("update_suggestions") || "Update Suggestions" : "View Matching Picks"}
            </button>
          </div>
        </div>
      );
    }

    return (
      <div className={`estimator-card ${!isModal ? "standalone-card" : ""}`} onClick={(e) => e.stopPropagation()}>
        <div className="budget-selection">
          <button
            type="button"
            className={`budget-btn ${budgetType === "comfort" ? "active" : ""}`}
            onClick={() => handleModeSelect("comfort")}
          >
            {t("comfort_budget")}
          </button>
          <button
            type="button"
            className={`budget-btn ${budgetType === "premium" ? "active" : ""}`}
            onClick={() => handleModeSelect("premium")}
          >
            {t("premium_budget")}
          </button>
        </div>

        <div className="input-group">
          <div className="input-row">
            <span className="row-label">{t("no_of_peoples") || t("no_of_people") || "Travelers"}:</span>
            <div className="counter-plain">
              <button type="button" onClick={() => setPeople(Math.max(1, people - 1))}>-</button>
              <span>{people}</span>
              <button type="button" onClick={() => setPeople(people + 1)}>+</button>
            </div>
          </div>
          <div className="input-row">
            <span className="row-label">{t("no_of_days") || "Days"}:</span>
            <div className="counter-plain">
              <button type="button" onClick={() => setDays(Math.max(1, days - 1))}>-</button>
              <span>{days}</span>
              <button type="button" onClick={() => setDays(days + 1)}>+</button>
            </div>
          </div>
        </div>

        {/* CATEGORY-WISE BREAKDOWN SLIDERS */}
        <div className="category-breakdown-box">
          <div className="breakdown-header">
            <span>Per Person / Day Breakdown</span>
            <strong>₹{dailyPerPerson.toLocaleString()}/day</strong>
          </div>

          {/* Stacked Bar */}
          <div className="stacked-bar" aria-hidden="true">
            {CATEGORY_META.map((cat) => {
              const pct = dailyPerPerson > 0 ? (rates[cat.key] / dailyPerPerson) * 100 : 25;
              return (
                <div
                  key={cat.key}
                  style={{ width: `${pct}%`, background: cat.color }}
                  title={`${cat.label}: ₹${rates[cat.key]}`}
                />
              );
            })}
          </div>

          <div className="slider-list">
            {CATEGORY_META.map((cat) => (
              <div key={cat.key} className="slider-item">
                <div className="slider-label-row">
                  <span className="dot-label">
                    <i style={{ background: cat.color }} /> {cat.label}
                  </span>
                  <strong>₹{rates[cat.key].toLocaleString()}</strong>
                </div>
                <input
                  type="range"
                  min={0}
                  max={cat.max}
                  step={50}
                  value={rates[cat.key]}
                  onChange={(e) => handleRateChange(cat.key, e.target.value)}
                  className="budget-range"
                />
              </div>
            ))}
          </div>

          <div className="live-planned-total">
            <span>Planned Total ({people} × {days}d):</span>
            <strong>₹{totalBudget.toLocaleString()}</strong>
          </div>
        </div>

        <button type="button" className="start-btn" onClick={() => setShowSummary(true)}>
          {t("start_trip") || "Review Trip Summary"}
        </button>

        {/* PLANNED VS SPENT EXPENSE LOGGER */}
        <div className="expense-logger-box">
          <div className="logger-head">
            <h4>Planned vs. Spent Tracker</h4>
            <span className={remainingBudget < 0 ? "over-budget" : "under-budget"}>
              {remainingBudget < 0
                ? `Over by ₹${Math.abs(remainingBudget).toLocaleString()}`
                : `₹${remainingBudget.toLocaleString()} left`}
            </span>
          </div>

          <div className="spent-progress-track">
            <div
              className={`spent-progress-fill ${remainingBudget < 0 ? "over" : ""}`}
              style={{ width: `${spentPct}%` }}
            />
          </div>
          <div className="spent-sub-stats">
            <span>Spent: ₹{totalSpent.toLocaleString()}</span>
            <span>Planned: ₹{totalBudget.toLocaleString()}</span>
          </div>

          <form className="logger-form" onSubmit={handleAddExpense}>
            <input
              type="number"
              min="1"
              placeholder="₹ Amount"
              value={logAmount}
              onChange={(e) => setLogAmount(e.target.value)}
              className="logger-input amount"
            />
            <select
              value={logCategory}
              onChange={(e) => setLogCategory(e.target.value)}
              className="logger-input cat"
            >
              <option value="Food">Food</option>
              <option value="Stay">Stay</option>
              <option value="Local Transport">Transport</option>
              <option value="Entry Tickets">Tickets</option>
            </select>
            <input
              type="text"
              placeholder="Note (e.g. Vada Pav)"
              value={logNote}
              onChange={(e) => setLogNote(e.target.value)}
              className="logger-input note"
            />
            <button type="submit" className="logger-add-btn" title="Add expense">
              <MdAddCircleOutline size={20} /> Add
            </button>
          </form>

          {expenses.length > 0 && (
            <div className="logged-expenses-list">
              {expenses.map((item) => (
                <div key={item.id} className="logged-expense-row">
                  <div>
                    <strong>{item.note}</strong>
                    <span>{item.category} · {item.time}</span>
                  </div>
                  <div className="logged-right">
                    <strong>₹{item.amount.toLocaleString()}</strong>
                    <button
                      type="button"
                      className="del-expense-btn"
                      onClick={() => removeExpense(item.id)}
                      aria-label="Delete expense"
                    >
                      <MdDeleteOutline size={18} />
                    </button>
                  </div>
                </div>
              ))}
              <button
                type="button"
                className="clear-logs-btn"
                onClick={() => setExpenses([])}
              >
                Clear Logged Expenses
              </button>
            </div>
          )}
        </div>
      </div>
    );
  };

  if (isModal) {
    return (
      <div className="estimator-overlay" onClick={handleClose}>
        {renderCalculatorContent()}
      </div>
    );
  }

  return (
    <div className="estimator-standalone-page">
      <div className="estimator-page-header">
        <button type="button" onClick={handleClose} className="estimator-back-btn" aria-label="Go back">
          <MdArrowBack size={22} />
        </button>
        <div>
          <h1>{t("expense_estimator") || "Expense Estimator"}</h1>
          <p>Customize daily Mumbai trip budgets & track live spending</p>
        </div>
        <div style={{ width: 42 }} />
      </div>
      {renderCalculatorContent()}
    </div>
  );
};

export default ExpenseEstimator;
