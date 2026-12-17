// Vercel Function: securely proxy browser API calls to the private backend service.
module.exports = async function handler(req, res) {
  const backendUrl = process.env.BACKEND_URL;

  if (!backendUrl) {
    return res.status(503).json({
      message: "Backend service binding is unavailable. Check the Vercel Services configuration."
    });
  }

  try {
    const targetUrl = new URL(req.url, backendUrl);
    const headers = new Headers();

    for (const [name, value] of Object.entries(req.headers)) {
      if (value == null || ["host", "connection", "content-length"].includes(name.toLowerCase())) {
        continue;
      }
      if (Array.isArray(value)) {
        for (const item of value) headers.append(name, item);
      } else {
        headers.set(name, value);
      }
    }

    let body;
    if (req.method !== "GET" && req.method !== "HEAD") {
      const chunks = [];
      for await (const chunk of req) chunks.push(chunk);
      body = Buffer.concat(chunks);
    }

    const upstream = await fetch(targetUrl, {
      method: req.method,
      headers,
      body
    });

    res.status(upstream.status);

    upstream.headers.forEach((value, name) => {
      if (!["transfer-encoding", "content-encoding", "content-length", "connection"].includes(name.toLowerCase())) {
        res.setHeader(name, value);
      }
    });

    if (typeof upstream.headers.getSetCookie === "function") {
      const cookies = upstream.headers.getSetCookie();
      if (cookies.length) res.setHeader("set-cookie", cookies);
    }

    const responseBody = Buffer.from(await upstream.arrayBuffer());
    return res.send(responseBody);
  } catch (error) {
    console.error("LocalSathi backend proxy error:", error);
    return res.status(502).json({ message: "Unable to reach the LocalSathi backend." });
  }
};
