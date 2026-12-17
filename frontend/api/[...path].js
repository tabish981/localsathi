// Vercel Function: proxy only same-site /api requests to the configured backend.
module.exports = async function handler(req, res) {
  const backendUrl = process.env.BACKEND_URL;

  if (!backendUrl) {
    return res.status(503).json({
      message: "Backend service binding is unavailable. Check the Vercel Services configuration."
    });
  }

  const allowedMethods = new Set(["GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"]);
  if (!allowedMethods.has(req.method)) {
    res.setHeader("Allow", [...allowedMethods].join(", "));
    return res.status(405).json({ message: "Method not allowed." });
  }

  try {
    const backend = new URL(backendUrl);
    if (backend.protocol !== "https:" && process.env.NODE_ENV === "production") {
      return res.status(500).json({ message: "Backend URL must use HTTPS in production." });
    }

    const incomingPath = new URL(req.url, "https://localsathi.invalid");
    if (!incomingPath.pathname.startsWith("/api/")) {
      return res.status(400).json({ message: "Invalid API path." });
    }

    const targetUrl = new URL(`${incomingPath.pathname}${incomingPath.search}`, backend);
    if (targetUrl.origin !== backend.origin) {
      return res.status(400).json({ message: "Invalid backend target." });
    }

    // Forward only headers the API needs. Never forward host/proxy/hop-by-hop headers.
    const headers = new Headers();
    for (const name of ["accept", "content-type", "authorization", "origin", "user-agent"]) {
      const value = req.headers[name];
      if (typeof value === "string") headers.set(name, value);
    }

    let body;
    if (req.method !== "GET" && req.method !== "HEAD") {
      const chunks = [];
      let totalBytes = 0;
      for await (const chunk of req) {
        totalBytes += chunk.length;
        if (totalBytes > 12 * 1024) {
          return res.status(413).json({ message: "Request body is too large." });
        }
        chunks.push(chunk);
      }
      body = Buffer.concat(chunks);
    }

    const upstream = await fetch(targetUrl, {
      method: req.method,
      headers,
      body
    });

    res.status(upstream.status);
    upstream.headers.forEach((value, name) => {
      const lowerName = name.toLowerCase();
      if (!["transfer-encoding", "content-encoding", "content-length", "connection", "keep-alive", "upgrade", "trailer"].includes(lowerName)) {
        res.setHeader(name, value);
      }
    });

    const responseBody = Buffer.from(await upstream.arrayBuffer());
    return res.send(responseBody);
  } catch (error) {
    console.error("LocalSathi backend proxy error:", error.message);
    return res.status(502).json({ message: "Unable to reach the LocalSathi backend." });
  }
};
