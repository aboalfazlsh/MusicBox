// Optional relay for Audius and iTunes (Cloudflare Worker). Put its URL in the app under "کلیدها".
const ALLOWED = ['api.audius.co', 'itunes.apple.com', 'audio-ssl.itunes.apple.com'];
const CORS = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'x-api-key, range' };
export default {
  async fetch(request) {
    if (request.method === 'OPTIONS') return new Response(null, { headers: CORS });
    const target = new URL(request.url).searchParams.get('url');
    if (!target || !ALLOWED.includes(new URL(target).hostname)) return new Response('blocked', { status: 403, headers: CORS });
    const headers = new Headers();
    for (const h of ['x-api-key', 'range']) if (request.headers.get(h)) headers.set(h, request.headers.get(h));
    const res = await fetch(target, { headers });
    const out = new Response(res.body, res);
    for (const [k, v] of Object.entries(CORS)) out.headers.set(k, v);
    return out;
  }
};
