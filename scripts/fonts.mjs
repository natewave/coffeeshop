import { mkdirSync, copyFileSync } from "node:fs";

mkdirSync("public/fonts", { recursive: true });
for (const [pkg, font, weight] of [
  ["@fontsource", "jersey-10", "400"],
  ["@fontsource-variable", "nunito", "wght"],
]) {
  const path = `node_modules/${pkg}/${font}`;
  copyFileSync(`${path}/files/${font}-latin-${weight}-normal.woff2`, `public/fonts/${font}.woff2`);
  copyFileSync(`${path}/LICENSE`, `public/fonts/${font}-license.txt`);
}
