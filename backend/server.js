require("dotenv").config(); // MUST be at the very top
const express = require("express");
const mongoose = require("mongoose");
const cors = require("cors");
const { GoogleGenerativeAI } = require("@google/generative-ai");

const app = express();

app.use(cors());
app.use(express.json());

app.get("/", (req, res) => {
  res.json({ message: "LocalSathi Backend is Running Successfully!" });
});

/* ================= DATABASE CONNECTION ================= */
// Connect on demand so Vercel can reuse the connection between function invocations.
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
  const { message } = req.body;
  if (!message) return res.status(400).json({ reply: "Please provide a message." });
  if (!genAI) {
    return res.status(503).json({ reply: "The AI service is not configured yet." });
  }

  const tryGenerate = async (modelName) => {
    const model = genAI.getGenerativeModel({
      model: modelName,
      generationConfig: {
        maxOutputTokens: 500,
        temperature: 0.7,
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

      User Question: ${message}
    `;

    const result = await model.generateContent(prompt);
    return result.response.text();
  };

  try {
    const responseText = await tryGenerate("gemini-1.5-flash-latest");
    return res.json({ reply: responseText });
  } catch (error) {
    console.warn(`Primary model failed (${error.message}). Trying fallback...`);

    try {
      const fallbackText = await tryGenerate("gemini-pro");
      return res.json({ reply: fallbackText });
    } catch (fallbackError) {
      console.error("Critical Failure:", fallbackError.message);

      let errorMsg = "I'm sorry, I'm having trouble connecting right now. Please try again soon.";
      if (fallbackError.message.includes("429")) {
        errorMsg = "We are receiving too many requests. Please wait a moment before trying again.";
      } else if (fallbackError.message.includes("404")) {
        errorMsg = "The AI service is currently unavailable. We're working on a fix!";
      }

      return res.status(500).json({ reply: errorMsg });
    }
  }
});

/* ================= AUTH & USER ROUTES ================= */
app.use("/api/auth", require("./routes/auth"));
app.use("/api/user", require("./routes/user"));
app.use("/api/reviews", require("./routes/reviews"));
app.use("/api/feedback", require("./routes/feedback"));
app.use("/api/contact", require("./routes/contact"));
app.use("/api/trips", require("./routes/trips"));

/* ================= ERROR HANDLING ================= */
app.use((error, req, res, next) => {
  console.error("LocalSathi API Error:", error);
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
