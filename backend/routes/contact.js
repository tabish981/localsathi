const express = require("express");
const router = express.Router();
const Contact = require("../models/Contact");
const nodemailer = require("nodemailer");
const { rateLimit } = require("express-rate-limit");

const contactLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 5,
  standardHeaders: "draft-8",
  legacyHeaders: false,
  message: { error: "Too many contact requests. Please try again later." }
});

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

router.post("/", contactLimiter, async (req, res) => {
  try {
    const body = req.body || {};
    const name = body.name;
    const email = body.email;
    const subject = body.subject;
    const message = body.message;

    if (
      typeof name !== "string" ||
      typeof email !== "string" ||
      typeof message !== "string" ||
      name.trim().length < 2 ||
      name.trim().length > 80 ||
      email.trim().length > 254 ||
      !emailPattern.test(email.trim()) ||
      !message.trim() ||
      message.length > 5000 ||
      (subject !== undefined && (typeof subject !== "string" || subject.length > 120))
    ) {
      return res.status(400).json({
        error: "Please provide a valid name, email, subject, and message."
      });
    }

    const normalizedName = name.trim();
    const normalizedEmail = email.trim().toLowerCase();
    const normalizedSubject = typeof subject === "string" && subject.trim()
      ? subject.trim()
      : "New Inquiry from LocalSathi";
    const normalizedMessage = message.trim();

    await Contact.create({
      name: normalizedName,
      email: normalizedEmail,
      subject: normalizedSubject,
      message: normalizedMessage
    });

    if (process.env.EMAIL_USER && process.env.EMAIL_PASS) {
      const transporter = nodemailer.createTransport({
        service: "gmail",
        auth: {
          user: process.env.EMAIL_USER,
          pass: process.env.EMAIL_PASS
        }
      });

      await transporter.sendMail({
        from: `"LocalSathi App" <${process.env.EMAIL_USER}>`,
        to: process.env.EMAIL_USER,
        subject: normalizedSubject,
        text: `From: ${normalizedName}\nEmail: ${normalizedEmail}\n\nMessage:\n${normalizedMessage}`,
        replyTo: normalizedEmail
      });
    }

    return res.status(201).json({
      success: true,
      message: "Message received! We will get back to you shortly."
    });
  } catch (error) {
    console.error("Contact Request Error:", error.message);
    return res.status(500).json({
      error: "Server error while processing your request."
    });
  }
});

module.exports = router;
