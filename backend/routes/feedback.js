const router = require("express").Router();
const Feedback = require("../models/Feedback");
const User = require("../models/User");
const auth = require("../middleware/auth");
const { rateLimit } = require("express-rate-limit");

const feedbackLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 5,
  standardHeaders: "draft-8",
  legacyHeaders: false,
  message: { error: "Too many feedback submissions. Please try again later." }
});

// Submit feedback for the authenticated account.
router.post("/", feedbackLimiter, auth, async (req, res) => {
  try {
    const body = req.body || {};
    const rating = Number(body.rating);
    const problem = typeof body.problem === "string" ? body.problem.trim() : "";
    const suggestion = typeof body.suggestion === "string" ? body.suggestion.trim() : "";

    if (
      !Number.isInteger(rating) || rating < 1 || rating > 5 ||
      problem.length > 2000 ||
      suggestion.length > 2000 ||
      (!problem && !suggestion)
    ) {
      return res.status(400).json({ error: "Please provide a rating and valid feedback." });
    }

    const user = await User.findById(req.user.id).select("name");
    if (!user) return res.status(401).json({ error: "Account not found." });

    await Feedback.create({
      userId: req.user.id,
      userName: user.name,
      rating,
      problem,
      suggestion
    });

    return res.status(201).json({ msg: "Submitted successfully" });
  } catch (err) {
    console.error("Feedback Submit Error:", err.message);
    return res.status(500).json({ error: "Failed to submit feedback." });
  }
});

// Public, read-only feedback snippets for the home-page slider.
router.get("/", async (req, res) => {
  try {
    const feedbacks = await Feedback.find()
      .sort({ date: -1 })
      .limit(10)
      .select("userName rating problem suggestion date")
      .lean();
    return res.json(feedbacks);
  } catch (err) {
    console.error("Feedback Fetch Error:", err.message);
    return res.status(500).json({ error: "Failed to fetch feedback." });
  }
});

module.exports = router;
