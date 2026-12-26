// Usage: node bridge.js <your_tiktok_username> [port]
// Forwards your TikTok LIVE chat to the Donut Tracker mod (default port 8765).
// Uses the unofficial tiktok-live-connector library - TikTok can change/break it at any time.
const { WebcastPushConnection } = require('tiktok-live-connector');

const username = (process.argv[2] || '').replace('@', '');
const port = process.argv[3] || 8765;
if (!username) { console.error('Usage: node bridge.js <tiktok_username> [port]'); process.exit(1); }

const conn = new WebcastPushConnection(username);
conn.connect()
  .then(s => console.log('Connected to TikTok live room', s.roomId))
  .catch(e => { console.error('Could not connect (are you live?):', e.message || e); process.exit(1); });

conn.on('chat', d => {
  fetch(`http://127.0.0.1:${port}/chat`, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ platform: 'tiktok', user: d.uniqueId, message: d.comment }),
  }).catch(() => {});
});
conn.on('disconnected', () => { console.log('Disconnected'); process.exit(0); });
