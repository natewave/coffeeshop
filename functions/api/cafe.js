export function onRequest({ request, env }) {
  const { origin } = new URL(request.url);
  if (request.headers.get("Origin") !== origin) {
    return new Response("Same origin only", { status: 403 });
  }
  if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket" &&
      request.method !== "POST") {
    return new Response("WebSocket required", { status: 426 });
  }
  // Preview deployments must never share a room directory with production.
  const directory = env.CAFE.idFromName(origin);
  return env.CAFE.get(directory).fetch(request);
}
