import fs from "node:fs/promises";
import path from "node:path";

// Netlify 构建时从 GitHub Release 拉取 APK 放到 public/，由 Netlify CDN 直接托管，
// 用户下载不再回源 GitHub。
const VERSION = "2.2.1";
const fileName = `guatiao-v${VERSION}.apk`;
const url = `https://github.com/mazhenzhou1996/guatiao/releases/download/v${VERSION}/${fileName}`;

const res = await fetch(url, {
  redirect: "follow",
  headers: { "User-Agent": "guatiao-netlify-build" },
});
if (!res.ok) throw new Error(`download APK failed: ${res.status} ${url}`);
const buf = Buffer.from(await res.arrayBuffer());
if (buf.length < 1_000_000) throw new Error(`APK too small: ${buf.length} bytes`);

const outDir = path.resolve("public");
await fs.mkdir(outDir, { recursive: true });
const outFile = path.join(outDir, fileName);
await fs.writeFile(outFile, buf);
console.log(`downloaded ${fileName} (${buf.length} bytes) -> ${outFile}`);