const router = require("express").Router();
const Trip = require("../models/Trip");
const auth = require("../middleware/auth");

// Create a trip for the authenticated account. Never trust a client-supplied userId.
router.post("/", auth, async (req, res) => {
  try {
    const body = req.body || {};
    const fields = ["from", "to", "mode", "distance", "cost"];
    const values = {};

    for (const field of fields) {
      if (typeof body[field] !== "string" || body[field].trim().length === 0 || body[field].length > 120) {
        return res.status(400).json({ message: `Invalid ${field} value.` });
      }
      values[field] = body[field].trim();
    }

    const distance = Number(values.distance);
    const cost = Number(values.cost);
    if (
      !Number.isFinite(distance) || distance < 0 || distance > 10000 ||
      !Number.isFinite(cost) || cost < 0 || cost > 1000000
    ) {
      return res.status(400).json({ message: "Invalid trip distance or cost." });
    }

    const trip = await Trip.create({ ...values, userId: req.user.id });
    return res.status(201).json(trip);
  } catch (err) {
    console.error("Trip Create Error:", err.message);
    return res.status(500).json({ message: "Unable to save trip." });
  }
});

// The authenticated user's trip history.
router.get("/me", auth, async (req, res) => {
  try {
    const trips = await Trip.find({ userId: req.user.id })
      .sort({ createdAt: -1 })
      .limit(100)
      .lean();
    return res.json(trips);
  } catch (err) {
    console.error("Trip Fetch Error:", err.message);
    return res.status(500).json({ message: "Unable to fetch trips." });
  }
});

// Delete only the authenticated user's trip history.
router.delete("/me", auth, async (req, res) => {
  try {
    await Trip.deleteMany({ userId: req.user.id });
    return res.json({ success: true });
  } catch (err) {
    console.error("Trip Delete Error:", err.message);
    return res.status(500).json({ message: "Unable to clear trip history." });
  }
});

module.exports = router;
