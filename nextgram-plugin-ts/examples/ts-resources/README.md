# Resource overrides

Applies TTF fonts, an OGG notification sound, an allowlisted string and chrome
colors through `ResourcesHost`. Add the referenced files under `assets/fonts/` and
`assets/sounds/` before packing; the example references them but does not ship
binary font or sound fixtures.

Fonts must be TTF/OTF (max 8 MB), sounds OGG/MP3/WAV (max 5 MB, 60 s), and the
manifest must declare every applied resource kind.
