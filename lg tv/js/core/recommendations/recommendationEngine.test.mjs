import { test } from "node:test";
import assert from "node:assert/strict";

import { buildTvRecommendationPlan } from "./recommendationEngine.js";

test("Test A: first-time TV user gets Discovery Mode with no fake personalized row", () => {
  const plan = buildTvRecommendationPlan([], [
    { id: "pop", title: "Popular Movies", items: [{ id: "tt1", type: "movie", name: "Dune", genres: ["Sci-Fi"] }] }
  ]);
  assert.equal(plan.mode, "discovery");
  assert.ok(plan.rows.every((r) => r.type !== "personalized"));
});

test("Test B & C: Avengers: Doomsday + 120 older history records power diverse recommendations", () => {
  const now = Date.now();
  const fiveYearsAgo = now - 5 * 365 * 86400000;
  const history = [
    { id: "tt21357150", type: "movie", title: "Avengers: Doomsday", genres: ["Action", "Sci-Fi", "Adventure"], lastWatchedAt: now, watchCount: 2 },
    ...Array.from({ length: 120 }, (_, i) => ({
      id: `ttold${i}`,
      type: "movie",
      title: `Mystery Classic ${i}`,
      genres: ["Mystery"],
      lastWatchedAt: fiveYearsAgo + i * 1000,
      watchCount: 1
    }))
  ];
  const catalog = [
    {
      id: "pop",
      title: "Popular",
      items: [
        { id: "tt1", type: "movie", name: "Avengers: Secret Wars", genres: ["Action", "Sci-Fi"], imdbRating: "8.2" },
        { id: "tt2", type: "movie", name: "Avengers: Endgame", genres: ["Action", "Sci-Fi"], imdbRating: "8.4" },
        { id: "tt3", type: "movie", name: "Avengers: Infinity War", genres: ["Action", "Sci-Fi"], imdbRating: "8.4" },
        { id: "tt4", type: "movie", name: "Avengers: Age of Ultron", genres: ["Action", "Sci-Fi"], imdbRating: "7.3" },
        { id: "tt5", type: "movie", name: "Guardians of the Galaxy", genres: ["Action", "Sci-Fi", "Adventure"], imdbRating: "8.0" },
        { id: "tt6", type: "movie", name: "Knives Out", genres: ["Mystery"], imdbRating: "7.9" }
      ]
    }
  ];
  const plan = buildTvRecommendationPlan(history, catalog, now);
  assert.equal(plan.mode, "personalized");
  const recRow = plan.rows.find((r) => r.id === "recommended-for-you");
  assert.ok(recRow);
  const avengersCount = recRow.items.filter((i) => i.name.startsWith("Avengers:")).length;
  assert.ok(avengersCount <= 3, "franchise must not dominate all slots");
  assert.ok(recRow.items.some((i) => i.id === "tt5"), "similar superhero sci-fi should be recommended");
  assert.ok(recRow.items.some((i) => i.id === "tt6"), "5-year-old mystery history must remain influential");
  const becauseRow = plan.rows.find((r) => r.id === "because-you-watched");
  assert.ok(becauseRow, "should build Because You Watched row when >= 3 similar items exist");
  assert.equal(becauseRow.title, "Because You Watched Avengers: Doomsday");
});

test("Discovery & Personalized modes surface Latest Releases and Upcoming (Theatrical / TBA) honestly", () => {
  const catalog = [
    {
      id: "pop",
      title: "Popular Movies",
      items: [
        { id: "m1", type: "movie", name: "Old Hit", genres: ["Drama"], released: "2024-05-01", releaseInfo: "2024" },
        { id: "m2", type: "movie", name: "Fresh Release", genres: ["Action"], released: "2026-11-12", releaseInfo: "2026" },
        { id: "m3", type: "movie", name: "Announced Slate", genres: ["Sci-Fi"], released: "", releaseInfo: "2026" }
      ]
    }
  ];
  const discovery = buildTvRecommendationPlan([], catalog);
  assert.equal(discovery.mode, "discovery");
  const latest = discovery.rows.find((r) => r.id === "latest-releases");
  const upcoming = discovery.rows.find((r) => r.id === "upcoming-tba");
  assert.ok(latest && latest.title === "Latest Releases (2026)");
  assert.equal(latest.items[0].id, "m2");
  assert.ok(upcoming && upcoming.title === "Upcoming (Theatrical / TBA)");
  assert.equal(upcoming.items[0].id, "m3");
});
