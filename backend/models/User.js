const mongoose = require("mongoose");

const userSchema = new mongoose.Schema(
  {
    name: {
      type: String,
      required: true,
      trim: true,
      minlength: 2,
      maxlength: 60
    },
    username: {
      type: String,
      required: true,
      unique: true,
      trim: true,
      lowercase: true,
      minlength: 3,
      maxlength: 30,
      match: /^[a-z0-9_.-]+$/
    },
    email: {
      type: String,
      required: true,
      unique: true,
      lowercase: true,
      trim: true,
      maxlength: 254,
      match: /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    },
    password: {
      type: String,
      required: true,
      select: false
    },
    phone: {
      type: String,
      default: "",
      maxlength: 30
    },
    dob: {
      type: String,
      default: "",
      maxlength: 20
    },
    gender: {
      type: String,
      enum: ["male", "female", "other"],
      default: "other"
    },
    avatar: {
      type: String,
      default: "",
      maxlength: 2000
    },
    budget: {
      type: String,
      enum: ["comfort", "premium", null],
      default: null
    },
    bio: {
      type: String,
      default: "",
      trim: true,
      maxlength: 200
    },
    favorites: {
      type: [String],
      default: []
    },
    badges: [{
      name: { type: String, required: true, maxlength: 80 },
      icon: { type: String, default: "", maxlength: 40 },
      date: { type: Date, default: Date.now },
      description: { type: String, default: "", maxlength: 200 }
    }],
    resetPasswordToken: {
      type: String,
      select: false
    },
    resetPasswordExpires: {
      type: Date,
      select: false
    }
  },
  {
    timestamps: true,
    collection: "users"
  }
);

module.exports = mongoose.model("User", userSchema);
