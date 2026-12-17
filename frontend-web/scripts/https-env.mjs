import { execSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

export function resolveCertPaths() {
  const rootDir = path.resolve(process.cwd(), "..");
  return {
    certFile: path.join(rootDir, "infra", "certs", "localhost.pem"),
    keyFile: path.join(rootDir, "infra", "certs", "localhost-key.pem"),
  };
}

export function ensureMkcertCaEnv(targetEnv = process.env) {
  if (targetEnv.NODE_EXTRA_CA_CERTS) {
    return;
  }
  try {
    const caRoot = execSync("mkcert -CAROOT", { encoding: "utf8" }).trim();
    const caPem = path.join(caRoot, "rootCA.pem");
    if (fs.existsSync(caPem)) {
      targetEnv.NODE_EXTRA_CA_CERTS = caPem;
    }
  } catch {
    // mkcert optional in environments using system CA
  }
}
