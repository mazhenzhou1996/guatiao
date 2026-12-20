import appHandler from "../../index.js";
import { Readable } from "node:stream";

export async function handler(event) {
  const query = event.rawQuery ? `?${event.rawQuery}` : "";
  const body = event.body
    ? Buffer.from(event.body, event.isBase64Encoded ? "base64" : "utf8")
    : Buffer.alloc(0);
  const req = Readable.from(body.length ? [body] : []);
  req.method = event.httpMethod;
  req.url = `${event.path}${query}`;
  req.headers = Object.fromEntries(
    Object.entries(event.headers || {}).map(([k, v]) => [k.toLowerCase(), v])
  );
  req.socket = { remoteAddress: req.headers["x-nf-client-connection-ip"] || "netlify" };

  let statusCode = 200;
  let headers = {};
  const chunks = [];
  const res = {
    writeHead(status, hdrs) {
      statusCode = status;
      headers = { ...headers, ...(hdrs || {}) };
      return this;
    },
    setHeader(name, value) {
      headers[name] = value;
    },
    end(chunk) {
      if (chunk) chunks.push(Buffer.isBuffer(chunk) ? chunk : Buffer.from(String(chunk)));
    },
  };

  await appHandler(req, res);
  return {
    statusCode,
    headers,
    body: Buffer.concat(chunks).toString("utf8"),
  };
}
