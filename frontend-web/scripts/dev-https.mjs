import { execSync, spawn } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

const rootDir = path.resolve(process.cwd(), "..");
const certFile = path.join(rootDir, "infra", "certs", "localhost.pem");
const keyFile = path.join(rootDir, "infra", "certs", "localhost-key.pem");

const env = { ...process.env };
if (!env.NODE_EXTRA_CA_CERTS) {
  try {
    const caRoot = execSync("mkcert -CAROOT", { encoding: "utf8" }).trim();
    const caPem = path.join(caRoot, "rootCA.pem");
    if (fs.existsSync(caPem)) {
      env.NODE_EXTRA_CA_CERTS = caPem;
    }
  } catch {
    // mkcert optional in environments using system CA
  }
}

const args = ["next", "dev", "--turbopack"];
if (fs.existsSync(certFile) && fs.existsSync(keyFile)) {
  args.push(
    "--experimental-https",
    "--experimental-https-cert",
    certFile,
    "--experimental-https-key",
    keyFile,
  );
}

const child = spawn("npx", args, {
  stdio: "inherit",
  shell: true,
  env,
});

child.on("exit", (code) => {
  process.exit(code ?? 0);
});
