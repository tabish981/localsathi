const express = require("express");
const router = express.Router();
const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const crypto = require("crypto");
const nodemailer = require("nodemailer");
const { rateLimit } = require("express-rate-limit");
const User = require("../models/User");
const authMiddleware = require("../middleware/auth");

const JWT_SECRET = process.env.JWT_SECRET;
if (!JWT_SECRET) {
  throw new Error("FATAL: JWT_SECRET environment variable is missing.");
}

const authLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 10,
  standardHeaders: "draft-8",
  legacyHeaders: false,
  message: { message: "Too many authentication attempts. Please try again later." }
});

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const usernamePattern = /^[a-z0-9_.-]+$/;

const issueToken = (user) => jwt.sign(
  { id: user._id.toString() },
  JWT_SECRET,
  { algorithm: "HS256", expiresIn: "24h" }
);

const publicUser = (user) => ({
  _id: user._id,
  name: user.name,
  username: user.username,
  email: user.email,
  gender: user.gender
});

const validPassword = (password) =>
  typeof password === "string" &&
  password.length >= 8 &&
  Buffer.byteLength(password, "utf8") <= 72;

/* ================= SIGNUP ================= */
router.post("/signup", authLimiter, async (req, res) => {
  try {
    const body = req.body || {};
    const { name, email, username, password } = body;
    const gender = ["male", "female", "other"].includes(body.gender)
      ? body.gender
      : "other";

    if (
      typeof name !== "string" ||
      typeof email !== "string" ||
      typeof username !== "string" ||
      !validPassword(password)
    ) {
      return res.status(400).json({
        message: "Please check the length and format of your signup details."
      });
    }

    const normalizedName = name.trim();
    const normalizedEmail = email.trim().toLowerCase();
    const normalizedUsername = username.trim().toLowerCase();

    if (
      normalizedName.length < 2 || normalizedName.length > 60 ||
      normalizedEmail.length > 254 || !emailPattern.test(normalizedEmail) ||
      normalizedUsername.length < 3 || normalizedUsername.length > 30 ||
      !usernamePattern.test(normalizedUsername)
    ) {
      return res.status(400).json({
        message: "Please provide valid name, email, and username details."
      });
    }

    const existingUser = await User.findOne({
      $or: [
        { email: normalizedEmail },
        { username: normalizedUsername }
      ]
    }).select("_id");

    if (existingUser) {
      return res.status(409).json({ message: "Email or username is already in use." });
    }

    const hashedPassword = await bcrypt.hash(password, 12);
    const user = await User.create({
      name: normalizedName,
      email: normalizedEmail,
      username: normalizedUsername,
      password: hashedPassword,
      gender
    });

    return res.status(201).json({
      token: issueToken(user),
      user: publicUser(user)
    });
  } catch (err) {
    if (err.code === 11000) {
      return res.status(409).json({ message: "Email or username is already in use." });
    }
    console.error("Signup Error:", err.message);
    return res.status(500).json({ message: "Unable to complete signup." });
  }
});

/* ================= LOGIN ================= */
router.post("/login", authLimiter, async (req, res) => {
  try {
    const body = req.body || {};
    const { email, password } = body;

    if (
      typeof email !== "string" ||
      typeof password !== "string" ||
      email.length > 254 ||
      Buffer.byteLength(password, "utf8") > 72 ||
      !emailPattern.test(email.trim())
    ) {
      return res.status(400).json({ message: "Please enter valid email and password." });
    }

    const user = await User.findOne({
      email: email.trim().toLowerCase()
    }).select("+password");

    if (!user || !(await bcrypt.compare(password, user.password))) {
      return res.status(401).json({ message: "Invalid credentials." });
    }

    return res.json({
      token: issueToken(user),
      user: publicUser(user)
    });
  } catch (err) {
    console.error("Login Error:", err.message);
    return res.status(500).json({ message: "Unable to complete login." });
  }
});

/* ================= PROFILE ================= */
router.get("/profile/:id", authMiddleware, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const user = await User.findById(req.params.id).select(
      "-password -resetPasswordToken -resetPasswordExpires"
    );
    if (!user) return res.status(404).json({ message: "User not found." });
    return res.json(user);
  } catch (err) {
    console.error("Profile Fetch Error:", err.message);
    return res.status(500).json({ message: "Unable to fetch profile." });
  }
});

/* ================= UPDATE PROFILE ================= */
router.put("/profile/:id", authMiddleware, async (req, res) => {
  try {
    if (req.user.id !== req.params.id) {
      return res.status(403).json({ message: "Access denied." });
    }

    const body = req.body || {};
    const updates = {};

    if (body.name !== undefined) {
      if (typeof body.name !== "string" || body.name.trim().length < 2 || body.name.trim().length > 60) {
        return res.status(400).json({ message: "Name must be between 2 and 60 characters." });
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
        return res.status(400).json({ message: "Invalid avatar value." });
      }
      updates.avatar = body.avatar;
    }
    if (body.gender !== undefined) {
      if (!["male", "female", "other"].includes(body.gender)) {
        return res.status(400).json({ message: "Invalid gender value." });
      }
      updates.gender = body.gender;
    }
    if (body.bio !== undefined) {
      if (typeof body.bio !== "string" || body.bio.length > 200) {
        return res.status(400).json({ message: "Bio must not exceed 200 characters." });
      }
      updates.bio = body.bio.trim();
    }

    const user = await User.findByIdAndUpdate(
      req.params.id,
      { $set: updates },
      { new: true, runValidators: true }
    ).select("-password -resetPasswordToken -resetPasswordExpires");

    if (!user) return res.status(404).json({ message: "User not found." });
    return res.json(user);
  } catch (err) {
    console.error("Profile Update Error:", err.message);
    return res.status(500).json({ message: "Unable to update profile." });
  }
});

/* ================= CHANGE PASSWORD ================= */
router.post("/change-password", authLimiter, authMiddleware, async (req, res) => {
  try {
    const body = req.body || {};
    const { oldPassword, newPassword } = body;

    if (
      typeof oldPassword !== "string" ||
      !oldPassword ||
      Buffer.byteLength(oldPassword, "utf8") > 72 ||
      !validPassword(newPassword)
    ) {
      return res.status(400).json({ message: "Please provide valid old and new passwords." });
    }

    const user = await User.findById(req.user.id).select("+password");
    if (!user) return res.status(404).json({ message: "User not found." });

    if (!(await bcrypt.compare(oldPassword, user.password))) {
      return res.status(401).json({ message: "Current password is incorrect." });
    }

    user.password = await bcrypt.hash(newPassword, 12);
    user.resetPasswordToken = undefined;
    user.resetPasswordExpires = undefined;
    await user.save();

    return res.json({ message: "Password updated successfully." });
  } catch (err) {
    console.error("Change Password Error:", err.message);
    return res.status(500).json({ message: "Unable to update password." });
  }
});

/* ================= FORGOT PASSWORD ================= */
router.post("/forgot-password", authLimiter, async (req, res) => {
  const genericMessage = "If an account exists for that email, password reset instructions will be sent.";

  try {
    const body = req.body || {};
    const email = body.email;

    if (typeof email !== "string" || email.length > 254 || !emailPattern.test(email.trim())) {
      return res.status(400).json({ message: "Please provide a valid email address." });
    }

    const user = await User.findOne({ email: email.trim().toLowerCase() });
    if (!user) return res.json({ message: genericMessage });

    if (!process.env.EMAIL_USER || !process.env.EMAIL_PASS) {
      console.error("Password reset email is not configured.");
      return res.json({ message: genericMessage });
    }

    const rawToken = crypto.randomBytes(32).toString("hex");
    user.resetPasswordToken = crypto.createHash("sha256").update(rawToken).digest("hex");
    user.resetPasswordExpires = new Date(Date.now() + 60 * 60 * 1000);
    await user.save();

    const frontendUrl = (process.env.FRONTEND_URL || "https://localsathi.vercel.app").replace(/\/$/, "");
    const resetURL = `${frontendUrl}/reset-password/${rawToken}`;

    const transporter = nodemailer.createTransport({
      service: "gmail",
      auth: {
        user: process.env.EMAIL_USER,
        pass: process.env.EMAIL_PASS
      }
    });

    try {
      await transporter.sendMail({
        to: user.email,
        from: `"LocalSathi Support" <${process.env.EMAIL_USER}>`,
        subject: "LocalSathi: Password Reset Request",
        text: `Use this link to reset your password. It expires in one hour: ${resetURL}`
      });
    } catch (mailError) {
      user.resetPasswordToken = undefined;
      user.resetPasswordExpires = undefined;
      await user.save();
      console.error("Password Reset Email Error:", mailError.message);
    }

    return res.json({ message: genericMessage });
  } catch (err) {
    console.error("Forgot Password Error:", err.message);
    return res.json({ message: genericMessage });
  }
});

/* ================= RESET PASSWORD ================= */
router.post("/reset-password/:token", authLimiter, async (req, res) => {
  try {
    const token = req.params.token;
    const body = req.body || {};
    const password = body.password;

    if (typeof token !== "string" || !/^[a-f0-9]{64}$/i.test(token)) {
      return res.status(400).json({ message: "Invalid or expired password reset link." });
    }
    if (!validPassword(password)) {
      return res.status(400).json({ message: "Password must be at least 8 characters and no more than 72 bytes." });
    }

    const hashedToken = crypto.createHash("sha256").update(token).digest("hex");
    const user = await User.findOne({
      resetPasswordToken: hashedToken,
      resetPasswordExpires: { $gt: new Date() }
    }).select("+resetPasswordToken +resetPasswordExpires");

    if (!user) {
      return res.status(400).json({ message: "Invalid or expired password reset link." });
    }

    user.password = await bcrypt.hash(password, 12);
    user.resetPasswordToken = undefined;
    user.resetPasswordExpires = undefined;
    await user.save();

    return res.json({
      message: "Password has been successfully reset. You can now log in."
    });
  } catch (err) {
    console.error("Reset Password Error:", err.message);
    return res.status(500).json({ message: "Unable to reset password." });
  }
});

module.exports = router;
