require("dotenv").config();

const express = require("express");
const mongoose = require("mongoose");
const cors = require("cors");
const helmet = require("helmet");
const { rateLimit } = require("express-rate-limit");
const { GoogleGenerativeAI } = require("@google/generative-ai");

const app = express();

const allowedOrigins = (process.env.CORS_ORIGINS ||
  "https://localsathi.vercel.app,http://localhost:5173")
  .split(",")
  .map((origin) => origin.trim())
  .filter(Boolean);

app.use(helmet());
app.use(cors({
  origin(origin, callback) {
    // Requests without an Origin header include same-origin and server-to-server calls.
    if (!origin || allowedOrigins.includes(origin)) {
      return callback(null, true);
    }
    return callback(new Error("Origin is not allowed by CORS."));
  },
  methods: ["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
  allowedHeaders: ["Content-Type", "Authorization"]
}));
app.use(express.json({ limit: "10kb" }));

const apiLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 100,
  standardHeaders: "draft-8",
  legacyHeaders: false,
  message: { message: "Too many requests. Please try again later." }
});
app.use("/api", apiLimiter);

app.get("/", (req, res) => {
  res.json({ message: "LocalSathi Backend is Running Successfully!" });
});

/* ================= DATABASE CONNECTION ================= */
const mongoUri =
  process.env.MONGO_URI ||
  (process.env.NODE_ENV === "production"
    ? null
    : "mongodb://127.0.0.1:27017/localsathi");

let mongoConnectionPromise;

async function ensureDatabase(req, res, next) {
  if (mongoose.connection.readyState === 1) return next();

  if (!mongoUri) {
    return res.status(500).json({
      message: "Database is not configured. Set the MONGO_URI environment variable."
    });
  }

  try {
    if (!mongoConnectionPromise) {
      mongoConnectionPromise = mongoose.connect(mongoUri);
    }
    await mongoConnectionPromise;
    return next();
  } catch (error) {
    mongoConnectionPromise = null;
    return next(error);
  }
}

app.use("/api", ensureDatabase);

/* ================= GEMINI AI SETUP ================= */
if (!process.env.GEMINI_API_KEY) {
  console.warn("GEMINI_API_KEY is not defined. LocalSathi AI chat will be unavailable.");
}
const genAI = process.env.GEMINI_API_KEY
  ? new GoogleGenerativeAI(process.env.GEMINI_API_KEY)
  : null;

/* ================= LOCALSATHI AI ================= */
app.post("/api/chat", async (req, res) => {
  const { message } = req.body || {};

  if (typeof message !== "string" || !message.trim() || message.length > 1000) {
    return res.status(400).json({
      reply: "Please enter a message of 1 to 1000 characters."
    });
  }

  if (!genAI) {
    return res.status(503).json({ reply: "The AI service is not configured yet." });
  }

  const tryGenerate = async (modelName) => {
    const model = genAI.getGenerativeModel({
      model: modelName,
      generationConfig: {
        maxOutputTokens: 500,
        temperature: 0.7
      }
    });

    const prompt = `
      Act as "LocalSathi AI", a professional and helpful Mumbai travel guide.
      Your personality: Knowledgeable, polite, and eager to help tourists explore Mumbai.
      Language: Respond ONLY in clear, helpful English.
      Tasks:
      1. Suggest top attractions (Gateway of India, Marine Drive, etc.).
      2. Provide information about local food (Vada Pav, Pav Bhaji).
      3. Help with transport options (Local trains, Taxis, Rickshaws).
      Rules:
      - Be concise (max 3-4 sentences).
      - Always offer a relevant travel tip.
      - Do not use slang.
      User Question: ${message.trim()}
    `;

    const result = await model.generateContent(prompt);
    return result.response.text();
  };

  try {
    const responseText = await tryGenerate("gemini-1.5-flash-latest");
    return res.json({ reply: responseText });
  } catch (error) {
    console.warn("Primary AI model failed:", error.message);
    try {
      const fallbackText = await tryGenerate("gemini-pro");
      return res.json({ reply: fallbackText });
    } catch (fallbackError) {
      console.error("AI service failure:", fallbackError.message);
      return res.status(503).json({
        reply: "The AI service is temporarily unavailable. Please try again soon."
      });
    }
  }
});

/* ================= API ROUTES ================= */
app.use("/api/auth", require("./routes/auth"));
app.use("/api/user", require("./routes/user"));
app.use("/api/reviews", require("./routes/reviews"));
app.use("/api/feedback", require("./routes/feedback"));
app.use("/api/contact", require("./routes/contact"));
app.use("/api/trips", require("./routes/trips"));

/* ================= ERROR HANDLING ================= */
app.use((error, req, res, next) => {
  console.error("LocalSathi API Error:", error.message);
  if (res.headersSent) return next(error);
  return res.status(500).json({ message: "Internal server error." });
});

/* ================= LOCAL DEVELOPMENT ================= */
if (require.main === module) {
  const PORT = process.env.PORT || 5000;
  app.listen(PORT, () => {
    console.log(`LocalSathi Backend running on port ${PORT}`);
  });
}

module.exports = app;
