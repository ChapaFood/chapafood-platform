import { spawn } from "node:child_process";
import fs from "node:fs";
import { ensureMkcertCaEnv, resolveCertPaths } from "./https-env.mjs";

const { certFile, keyFile } = resolveCertPaths();
const env = { ...process.env };
ensureMkcertCaEnv(env);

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
