# SDK contract

`sdk-contract.json` is generated from the emitted `packages/plugin/dist/*.d.ts`
files by `pnpm contract`. It lists every exported interface, type, function and
constant per module, including interface members and value-object fields.

The contract is a review aid, not a runtime schema. Validation lives in
`@nextgram/plugin` (`validateUiTree`) and `@nextgram/cli` (`validateManifest`,
`verify`).
