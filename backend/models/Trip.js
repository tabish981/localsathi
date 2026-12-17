const mongoose = require("mongoose");

const TripSchema = new mongoose.Schema({
  userId: { type: String, required: true, index: true },
  from: { type: String, required: true, trim: true, maxlength: 120 },
  to: { type: String, required: true, trim: true, maxlength: 120 },
  mode: { type: String, required: true, trim: true, maxlength: 40 },
  distance: { type: String, required: true, maxlength: 40 },
  cost: { type: String, required: true, maxlength: 40 },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model("Trip", TripSchema);
