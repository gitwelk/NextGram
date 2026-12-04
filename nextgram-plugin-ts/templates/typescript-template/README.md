# TypeScript plugin template

1. Change `id`, `name`, `description` and `author` in `plugin.json`.
2. Install and build:

   ```sh
   pnpm install
   pnpm build
   pnpm pack --unsigned
   pnpm verify build/*.ngp
   ```

`script/main.js` is a single IIFE produced by esbuild. `definePlugin` assigns the
plugin object to `globalThis.__ngp_plugin__` when the host evaluates the bundle.

Replace `assets/icon.png` with a 512x512 PNG or WebP before publishing.
