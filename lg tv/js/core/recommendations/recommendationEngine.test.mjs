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
});
