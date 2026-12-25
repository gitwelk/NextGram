# @nextgram/cli

`nextgram-plugin` scaffolds, validates, inspects, builds, packs, signs and verifies
NextGram `.ngp` packages.

```sh
nextgram-plugin init my-plugin --id com.example.hello --template settings
nextgram-plugin doctor my-plugin
nextgram-plugin inspect permissions --json
nextgram-plugin inspect llms
nextgram-plugin keygen --out keys
nextgram-plugin build
nextgram-plugin pack --key keys/author.key.pem --cert keys/author.cert.pem
nextgram-plugin verify build/*.ngp
nextgram-plugin dev --push
```

`inspect` reads bundled `sdk-catalog.json`, `sdk-contract.json` and `llms.txt` from
`dist/data/`, so it works standalone without the NextGram source tree.

The published package declares esbuild and TypeScript as dependencies. Both can be
overridden with `--esbuild`, `--tsc`, `NEXTGRAM_ESBUILD` and `NEXTGRAM_TSC`.
Signing uses OpenSSL from `PATH`, `--openssl` or `NEXTGRAM_OPENSSL`.
