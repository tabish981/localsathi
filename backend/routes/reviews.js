const express = require("express");
const router = express.Router();
const Review = require("../models/Review");
const User = require("../models/User");
const auth = require("../middleware/auth");

// Public read-only review list.
router.get("/:placeId", async (req, res) => {
  try {
    const { placeId } = req.params;
    if (typeof placeId !== "string" || placeId.length < 1 || placeId.length > 120) {
      return res.status(400).json({ error: "Invalid place identifier." });
    }

    const reviews = await Review.find({ placeId })
      .sort({ createdAt: -1 })
      .limit(100)
      .select("placeId placeName userName rating comment createdAt")
      .lean();

    return res.json(reviews);
  } catch (err) {
    console.error("Review Fetch Error:", err.message);
    return res.status(500).json({ error: "Failed to fetch reviews." });
  }
});

// Only authenticated users can publish reviews. Display name comes from the account.
router.post("/", auth, async (req, res) => {
  try {
    const body = req.body || {};
    const { placeId, placeName, rating, comment } = body;

    if (
      typeof placeId !== "string" || !placeId.trim() || placeId.length > 120 ||
      typeof placeName !== "string" || !placeName.trim() || placeName.length > 120 ||
      !Number.isInteger(rating) || rating < 1 || rating > 5 ||
      typeof comment !== "string" || !comment.trim() || comment.length > 1200
    ) {
      return res.status(400).json({ error: "Please provide valid review details." });
    }

    const user = await User.findById(req.user.id).select("name");
    if (!user) {
      return res.status(401).json({ error: "Account not found." });
    }

    const savedReview = await Review.create({
      userId: req.user.id,
      placeId: placeId.trim(),
      placeName: placeName.trim(),
      userName: user.name,
      rating,
      comment: comment.trim()
    });

    return res.status(201).json(savedReview);
  } catch (err) {
    console.error("Review Create Error:", err.message);
    return res.status(500).json({ error: "Failed to submit review." });
  }
});

module.exports = router;
