import { TmdbEntityBrowseScreen } from "../ui/screens/tmdb/tmdbEntityBrowseScreen.js";

const registry =
  typeof globalThis !== "undefined" && globalThis.AuramoviesRouteChunks
    ? globalThis.AuramoviesRouteChunks
    : null;

if (!registry || typeof registry.register !== "function") {
  throw new Error("Auramovies route chunk runtime is not available");
}

registry.register("tmdbEntityBrowse", { TmdbEntityBrowseScreen });
