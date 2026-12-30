import { test } from "node:test";
import assert from "node:assert/strict";

import {
  DEFAULT_FRESH_INSTALL_INTERFACE,
  INTERFACE_MODES,
  resolveInterfaceMode
} from "./interfacePreferences.js";

test("fresh install defaults to aether_glass", () => {
  assert.equal(DEFAULT_FRESH_INSTALL_INTERFACE, "aether_glass");
  assert.equal(resolveInterfaceMode(null), "aether_glass");
  assert.equal(resolveInterfaceMode(""), "aether_glass");
});

test("stable identifiers resolve accurately", () => {
  assert.equal(resolveInterfaceMode("aether_glass"), "aether_glass");
  assert.equal(resolveInterfaceMode("DEFAULT"), "default");
  assert.equal(resolveInterfaceMode("  default "), "default");
});

test("unknown or corrupt stored values safely fall back to default", () => {
  assert.equal(resolveInterfaceMode("legacy_broken"), "default");
  assert.equal(resolveInterfaceMode("v99"), "default");
});

test("interface display names and descriptions match specification", () => {
  assert.deepEqual(
    INTERFACE_MODES.map((m) => ({ id: m.id, displayName: m.displayName })),
    [
      { id: "aether_glass", displayName: "Aether Glass" },
      { id: "default", displayName: "Default" }
    ]
  );
});
