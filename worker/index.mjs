export { CafeSessions } from "./cafe.mjs";

export default {
  fetch(request, env) {
    const { origin, pathname } = new URL(request.url);
    if (pathname !== "/api/cafe") return env.ASSETS.fetch(request);

    if (request.headers.get("Origin") !== origin) {
      return new Response("Same origin only", { status: 403 });
    }
    const upgrade = request.method === "GET" &&
      request.headers.get("Upgrade")?.toLowerCase() === "websocket";
    if (!upgrade && request.method !== "POST") {
      return new Response("WebSocket required", { status: 426 });
    }

    // Keep local, workers.dev and custom-domain guests in separate directories.
    return env.CAFE.getByName(origin).fetch(request);
  }
};
