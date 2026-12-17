const jwt = require("jsonwebtoken");

const JWT_SECRET = process.env.JWT_SECRET;

if (!JWT_SECRET) {
  throw new Error("FATAL: JWT_SECRET environment variable is missing.");
}

const authMiddleware = (req, res, next) => {
  const authHeader = req.headers.authorization;

  if (
    typeof authHeader !== "string" ||
    !authHeader.startsWith("Bearer ")
  ) {
    return res.status(401).json({ message: "Authentication required." });
  }

  const token = authHeader.slice(7).trim();
  if (!token) {
    return res.status(401).json({ message: "Invalid authentication token." });
  }

  try {
    const decoded = jwt.verify(token, JWT_SECRET, {
      algorithms: ["HS256"]
    });

    if (!decoded || typeof decoded.id !== "string") {
      return res.status(401).json({ message: "Invalid authentication token." });
    }

    req.user = decoded;
    return next();
  } catch (err) {
    return res.status(401).json({
      message: "Invalid or expired authentication token."
    });
  }
};

module.exports = authMiddleware;
