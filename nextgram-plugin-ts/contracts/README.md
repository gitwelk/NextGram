# SDK contract

`sdk-contract.json` is generated from the emitted `packages/plugin/dist/*.d.ts`
files by `pnpm contract`. It lists every exported interface, type, function and
constant per module, including interface members and value-object fields.
`pnpm contract:check` fails when the committed contract is stale.

`packages/plugin/src/generated/sdk-schema.ts` is derived from this contract by
`pnpm schema`. `pnpm schema:check` fails when the generated file is stale or was
edited by hand; `pnpm test` runs that check. The generated schema map is sorted,
validated and must not be edited directly.

`sdk-catalog.json` and the self-contained reference `llms.txt`
(`packages/plugin/llms.txt` and `docs/plugins/llms.txt`) are generated from
`packages/plugin/src/catalog.ts` by `pnpm catalog`. `pnpm catalog:check` (included in
`pnpm test`) fails on drift. Both files are bundled into `@nextgram/cli` for offline
`nextgram-plugin inspect`.

The contract is a review aid, not a runtime schema. Validation lives in
`@nextgram/plugin` (`validateUiTree`) and `@nextgram/cli` (`validateManifest`,
`verify`).
