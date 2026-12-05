import { checkSchema, writeSchema } from "../packages/cli/dist/schema.js";

const check = process.argv.includes("--check");
const root = process.cwd();

if (check) {
  const result = checkSchema(root);
  if (result.ok) {
    process.stdout.write(`${result.message}\n`);
  } else {
    process.stderr.write(`${result.message}\n`);
    process.exitCode = 1;
  }
} else {
  const result = writeSchema(root);
  process.stdout.write(`wrote ${result.path} (${result.modules} modules, ${result.exports} exports)\n`);
}
