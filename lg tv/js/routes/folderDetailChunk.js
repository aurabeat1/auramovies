import { FolderDetailScreen } from "../ui/screens/collection/folderDetailScreen.js";

const registry =
  typeof globalThis !== "undefined" && globalThis.AuramoviesRouteChunks
    ? globalThis.AuramoviesRouteChunks
    : null;

if (!registry || typeof registry.register !== "function") {
  throw new Error("Auramovies route chunk runtime is not available");
}

registry.register("folderDetail", { FolderDetailScreen });
