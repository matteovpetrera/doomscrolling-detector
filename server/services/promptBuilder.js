import fs from "fs";

export function buildPrompt(path, data) {
  const template = fs.readFileSync(`./prompts/${path}`, "utf8");
  return template.replace("{JSON_DATA}", JSON.stringify(data, null, 2));
}
