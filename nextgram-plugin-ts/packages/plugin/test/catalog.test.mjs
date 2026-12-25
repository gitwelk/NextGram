import test from "node:test";
import assert from "node:assert/strict";
import {
  PERMISSION_RISK,
  PERMISSION_CATALOG,
  EVENT_CATALOG,
  SCREEN_CATALOG,
  SLOT_CATALOG,
  ErrorCode,
  ERROR_DESCRIPTIONS,
} from "../dist/index.js";

test("PERMISSION_CATALOG covers every known permission with matching risk", () => {
  const catalogNames = new Set(PERMISSION_CATALOG.map((entry) => entry.name));
  const riskNames = Object.keys(PERMISSION_RISK);
  assert.equal(catalogNames.size, riskNames.length);
  for (const entry of PERMISSION_CATALOG) {
    assert.equal(entry.risk, PERMISSION_RISK[entry.name]);
    assert.equal(entry.defaultGranted, PERMISSION_RISK[entry.name] === "low");
  }
});

test("ERROR_DESCRIPTIONS covers every ErrorCode", () => {
  for (const code of Object.values(ErrorCode)) {
    assert.ok(ERROR_DESCRIPTIONS[code] && ERROR_DESCRIPTIONS[code].length > 0, `Missing description for ${code}`);
  }
});

test("EVENT_CATALOG, SCREEN_CATALOG and SLOT_CATALOG contain unique entries and known permissions", () => {
  const eventNames = new Set(EVENT_CATALOG.map((entry) => entry.name));
  assert.equal(eventNames.size, EVENT_CATALOG.length);
  for (const entry of EVENT_CATALOG) {
    if (entry.requiredPermission !== null) {
      assert.ok(Object.prototype.hasOwnProperty.call(PERMISSION_RISK, entry.requiredPermission));
    }
  }
  const screenKeys = new Set(SCREEN_CATALOG.map((entry) => entry.key));
  assert.equal(screenKeys.size, SCREEN_CATALOG.length);
  const slotKeys = new Set(SLOT_CATALOG.map((entry) => entry.key));
  assert.equal(slotKeys.size, SLOT_CATALOG.length);
});
