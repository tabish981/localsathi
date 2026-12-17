const mongoose = require("mongoose");

const ReviewSchema = new mongoose.Schema({
  userId: {
    type: String,
    index: true
  },
  placeId: {
    type: String,
    required: true,
    trim: true,
    maxlength: 120
  },
  placeName: {
    type: String,
    required: true,
    trim: true,
    maxlength: 120
  },
  userName: {
    type: String,
    required: true,
    trim: true,
    maxlength: 80
  },
  rating: {
    type: Number,
    required: true,
    min: 1,
    max: 5
  },
  comment: {
    type: String,
    required: true,
    trim: true,
    maxlength: 1200
  },
  createdAt: {
    type: Date,
    default: Date.now
  }
});

module.exports = mongoose.model("Review", ReviewSchema);
