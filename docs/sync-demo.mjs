// 把编好的演示放进网站：优先正式版，没有就用开发版。
import { cpSync, existsSync, rmSync } from "node:fs";
import { fileURLToPath } from "node:url";

const out = fileURLToPath(new URL("public/compose", import.meta.url));
const built = ["productionExecutable", "developmentExecutable"].map((d) => fileURLToPath(new URL(`../demo/build/dist/wasmJs/${d}`, import.meta.url)));
const from = process.argv[2] === "dev" ? built[1] : built.find((d) => existsSync(d));
if (!from || !existsSync(from)) throw new Error("先编演示：./gradlew :demo:wasmJsBrowserDistribution");
rmSync(out, { recursive: true, force: true });
cpSync(from, out, { recursive: true });
console.log(`演示来自 ${from}`);
