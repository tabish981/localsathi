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

    const body = req.body || {};
    const updates = {};

    if (body.name !== undefined) {
      if (typeof body.name !== "string" || body.name.trim().length < 2 || body.name.trim().length > 60) {
        return res.status(400).json({ message: "Invalid name." });
      }
      updates.name = body.name.trim();
    }
    if (body.phone !== undefined) {
      if (typeof body.phone !== "string" || body.phone.length > 30) {
        return res.status(400).json({ message: "Invalid phone number." });
      }
      updates.phone = body.phone.trim();
    }
    if (body.dob !== undefined) {
      if (typeof body.dob !== "string" || body.dob.length > 20) {
        return res.status(400).json({ message: "Invalid date of birth." });
      }
      updates.dob = body.dob.trim();
    }
    if (body.avatar !== undefined) {
      if (typeof body.avatar !== "string" || body.avatar.length > 2000) {
        return res.status(400).json({ message: "Invalid avatar." });
      }
      updates.avatar = body.avatar;
    }
    if (body.gender !== undefined) {
      if (!["male", "female", "other"].includes(body.gender)) {
        return res.status(400).json({ message: "Invalid gender." });
      }
      updates.gender = body.gender;
    }
    if (body.bio !== undefined) {
      if (typeof body.bio !== "string" || body.bio.length > 200) {
        return res.status(400).json({ message: "Bio must not exceed 200 characters." });
      }
      updates.bio = body.bio.trim();
    }

    const updatedUser = await User.findByIdAndUpdate(
      req.params.id,
      { $set: updates },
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

    await Review.deleteMany({ userId: req.params.id });
    // Remove legacy reviews created before review ownership IDs were stored.
    if (targetUser.username) {
      await Review.deleteMany({ userName: targetUser.username, userId: { $exists: false } });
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
