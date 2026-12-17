import { spawn } from "node:child_process";
import fs from "node:fs";
import http from "node:http";
import https from "node:https";
import next from "next";
import { ensureMkcertCaEnv, resolveCertPaths } from "./https-env.mjs";

const isChildServe = process.argv.includes("--serve");
if (!isChildServe && !process.env.NODE_EXTRA_CA_CERTS) {
  const env = { ...process.env };
  ensureMkcertCaEnv(env);
  if (env.NODE_EXTRA_CA_CERTS) {
    const child = spawn(process.execPath, [process.argv[1], "--serve"], {
      stdio: "inherit",
      env,
    });
    child.on("exit", (code) => process.exit(code ?? 0));
  } else {
    await startServer();
  }
} else {
  await startServer();
}

async function startServer() {
  const port = Number.parseInt(process.env.PORT ?? "3000", 10);
  const hostname = "127.0.0.1";
  const { certFile, keyFile } = resolveCertPaths();
  const hasCerts = fs.existsSync(certFile) && fs.existsSync(keyFile);

  const app = next({ dev: false, hostname, port });
  const handle = app.getRequestHandler();

  await app.prepare();

  const server = hasCerts
    ? https.createServer(
        {
          key: fs.readFileSync(keyFile),
          cert: fs.readFileSync(certFile),
        },
        (req, res) => handle(req, res),
      )
    : http.createServer((req, res) => handle(req, res));

  server.listen(port, hostname, () => {
    const protocol = hasCerts ? "https" : "http";
    console.log(
      `ChapaFood Web (production HTTPS) ready on ${protocol}://localhost:${port}`,
    );
  });
}
