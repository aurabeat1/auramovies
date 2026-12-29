import * as internals from "./settingsScreenContext.js";

export function renderPlaybackAudioBody(model) {
  const { t, labelForPlaybackLanguage } = internals;
  const spatialLabels = {
    standard: "Standard (Default)",
    openjoc: "OpenJOC (Atmos Spatial)",
    aether: "AetherEngine (Apple)"
  };
  const selectedEngine = model.player.spatialAudioEngine || "standard";
  return `
          <div class="settings-stack">
            ${this.renderActionRow({
              focusKey: "playback:audioLanguage",
              title: t("audio_preferred_lang"),
              value: labelForPlaybackLanguage(model.player.preferredAudioLanguage)
            })}
            ${this.renderActionRow({
              focusKey: "playback:secondaryAudioLanguage",
              title: t("sub_secondary_lang"),
              value: labelForPlaybackLanguage(model.player.secondaryPreferredAudioLanguage)
            })}
            ${this.renderActionRow({
              focusKey: "playback:spatialAudioEngine",
              title: "Spatial Audio Engine",
              value: spatialLabels[selectedEngine] || spatialLabels.standard
            })}
          </div>
        `;
}
