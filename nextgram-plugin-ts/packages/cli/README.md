# @nextgram/cli

`nextgram-plugin` builds, packs, signs and verifies NextGram `.ngp` packages.

```sh
nextgram-plugin build
nextgram-plugin pack --key key.pem --cert cert.pem
nextgram-plugin verify build/*.ngp
nextgram-plugin dev --push
```

The published package declares esbuild and TypeScript as dependencies. Both can be
overridden with `--esbuild`, `--tsc`, `NEXTGRAM_ESBUILD` and `NEXTGRAM_TSC`.
Signing uses OpenSSL from `PATH`, `--openssl` or `NEXTGRAM_OPENSSL`.
