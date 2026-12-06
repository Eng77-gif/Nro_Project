// Cloudflare Pages Function: chuyển tiếp /api/* và /icon/* sang web server trong server game (BACKEND_URL, thường là
// hostname của Cloudflare Tunnel), kèm IP thật của người chơi. Trình duyệt chỉ thấy 1 tên miền nên không cần CORS.
// Biến môi trường (Pages > Settings > Variables): BACKEND_URL (vd. https://api.ten-mien.com), PROXY_KEY (bí mật, trùng web.proxy.key).
export async function proxy({ request, env }) {
  const url = new URL(request.url);
  // server chạy trên Termux (link trycloudflare đổi mỗi lần bật) tự báo địa chỉ, lưu ở KV BACKEND_KV
  const saved = env.BACKEND_KV ? await env.BACKEND_KV.get('backend', 'json') : null;
  if (url.pathname === '/api/_backend' && request.method === 'POST') return register(request, env, saved);
  const backend = String((saved && saved.url) || env.BACKEND_URL || '').replace(/\/+$/, '');
  const key = (saved && saved.key) || env.PROXY_KEY;
  if (!backend) return json(503, 'Trang web chưa cấu hình BACKEND_URL');
  const headers = new Headers();
  for (const h of ['content-type', 'x-token', 'authorization']) { // authorization: giữ cho cổng ngoài cần header này
    const v = request.headers.get(h);
    if (v) headers.set(h, v);
  }
  // server chỉ tin IP này khi kèm đúng PROXY_KEY (xem WebServer.clientIp)
  headers.set('x-nro-client-ip', request.headers.get('cf-connecting-ip') || '');
  if (key) headers.set('x-nro-proxy-key', key);
  const init = { method: request.method, headers, redirect: 'manual' };
  if (request.method !== 'GET' && request.method !== 'HEAD') init.body = await request.arrayBuffer();
  try {
    const res = await fetch(backend + url.pathname + url.search, init);
    const type = res.headers.get('content-type') || '';
    if (url.pathname.startsWith('/api/') && !type.includes('json')) {
      // không phải web server của game trả lời (server cũ chưa có web, cổng 8080 bị chương trình khác chiếm...)
      return json(502, `Máy chủ game chưa bật trang web (HTTP ${res.status}). Cập nhật server bản mới rồi khởi động lại.`);
    }
    const out = new Headers({ 'x-content-type-options': 'nosniff' });
    for (const h of ['content-type', 'cache-control']) {
      const v = res.headers.get(h);
      if (v) out.set(h, v);
    }
    return new Response(res.body, { status: res.status, headers: out });
  } catch (e) {
    return json(502, 'Máy chủ game đang bảo trì hoặc không kết nối được, thử lại sau');
  }
}

// {url, key}: khoá do máy chủ Termux tự tạo; lần đầu được ghi nhận, các lần sau phải trùng khoá (xoá key "backend" trong KV để đổi máy)
async function register(request, env, saved) {
  if (!env.BACKEND_KV) return json(404, 'Không hỗ trợ');
  let b;
  try { b = await request.json(); } catch (e) { return json(400, 'Sai dữ liệu'); }
  const u = String(b.url || ''), k = String(b.key || '');
  if (!/^https:\/\/[a-z0-9-]+\.trycloudflare\.com$/.test(u) || k.length < 16) return json(400, 'Sai dữ liệu');
  if (saved && saved.key && saved.key !== k) return json(403, 'Sai khoá');
  await env.BACKEND_KV.put('backend', JSON.stringify({ url: u, key: k }));
  return new Response('{"ok":true}', { headers: { 'content-type': 'application/json' } });
}

function json(status, error) {
  return new Response(JSON.stringify({ error }), { status, headers: { 'content-type': 'application/json; charset=utf-8' } });
}
