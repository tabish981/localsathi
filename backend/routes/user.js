const router = require("express").Router();
const User = require("../models/User");
const Trip = require("../models/Trip");
const Feedback = require("../models/Feedback");
const Review = require("../models/Review");
const auth = require("../middleware/auth");

// @route   PUT /api/user/:id
// @desc    Update user profile data
router.put("/:id", auth, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const { name, email, username, phone, dob, avatar, gender, budget, bio } = req.body || {};

    if (username || email) {
      const existingUser = await User.findOne({
        $or: [
          ...(email ? [{ email }] : []),
          ...(username ? [{ username }] : [])
        ],
        _id: { $ne: req.params.id }
      });

      if (existingUser) {
        return res.status(400).json({ message: "Username or email already in use." });
      }
    }

    const updatedUser = await User.findByIdAndUpdate(
      req.params.id,
      { $set: { name, email, username, phone, dob, avatar, gender, budget, bio } },
      { new: true, runValidators: true }
    ).select("-password -resetPasswordToken -resetPasswordExpires");

    if (!updatedUser) {
      return res.status(404).json({ message: "User not found." });
    }

    return res.json(updatedUser);
  } catch (err) {
    console.error("Update Error:", err.message);
    return res.status(500).json({ message: "Update failed." });
  }
});

// @route   GET /api/user/:id
// @desc    Get the authenticated user's profile
router.get("/:id", auth, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const user = await User.findById(req.params.id).select(
      "-password -resetPasswordToken -resetPasswordExpires"
    );

    if (!user) {
      return res.status(404).json({ message: "User not found." });
    }

    return res.json(user);
  } catch (err) {
    console.error("Profile Fetch Error:", err.message);
    return res.status(500).json({ message: "Server error fetching profile." });
  }
});

// @route   POST /api/user/:id/favorite
// @desc    Toggle a place as favorite
router.post("/:id/favorite", auth, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const { placeKey } = req.body || {};

    if (
      typeof placeKey !== "string" ||
      placeKey.trim().length === 0 ||
      placeKey.length > 100
    ) {
      return res.status(400).json({ message: "Invalid place key." });
    }

    const user = await User.findById(req.params.id);
    if (!user) {
      return res.status(404).json({ message: "User not found." });
    }

    const normalizedPlaceKey = placeKey.trim();
    const index = user.favorites.indexOf(normalizedPlaceKey);

    if (index === -1) {
      user.favorites.push(normalizedPlaceKey);
    } else {
      user.favorites.splice(index, 1);
    }

    await user.save();
    return res.json(user.favorites);
  } catch (err) {
    console.error("Favorite Toggle Error:", err.message);
    return res.status(500).json({ message: "Favorite toggle failed." });
  }
});

// @route   POST /api/user/:id/badge
// @desc    Unlock the Mumbai Explorer badge when the user has favorited 3 places
router.post("/:id/badge", auth, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const user = await User.findById(req.params.id);
    if (!user) {
      return res.status(404).json({ message: "User not found." });
    }

    // Badge eligibility is decided by the server, never by client-supplied badge details.
    if (user.favorites.length < 3) {
      return res.status(400).json({
        message: "You need to favorite at least 3 places to unlock this badge."
      });
    }

    const badgeName = "Mumbai Explorer";
    const alreadyUnlocked = user.badges.some((badge) => badge.name === badgeName);

    if (alreadyUnlocked) {
      return res.status(200).json(user.badges);
    }

    user.badges.push({
      name: badgeName,
      icon: "🏆",
      description: "Unlocked for favoriting 3 iconic places!",
      date: new Date()
    });

    await user.save();
    return res.json(user.badges);
  } catch (err) {
    console.error("Badge Unlock Error:", err.message);
    return res.status(500).json({ message: "Badge unlock failed." });
  }
});

// @route   DELETE /api/user/:id
// @desc    Delete user account and associated data
router.delete("/:id", auth, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const targetUser = await User.findById(req.params.id);
    if (!targetUser) {
      return res.status(404).json({ message: "User not found." });
    }

    await Trip.deleteMany({ userId: req.params.id });
    await Feedback.deleteMany({ userId: req.params.id });

    if (targetUser.username) {
      await Review.deleteMany({ userName: targetUser.username });
    }

    await User.findByIdAndDelete(req.params.id);

    return res.json({
      message: "Account and all associated data deleted successfully."
    });
  } catch (err) {
    console.error("Delete Error:", err.message);
    return res.status(500).json({ message: "Deletion failed." });
  }
});

module.exports = router;
