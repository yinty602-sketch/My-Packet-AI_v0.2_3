import express from "express";
import multer from "multer";
import dotenv from "dotenv";
import fs from "fs";
import path from "path";
import crypto from "crypto";

dotenv.config();
const { BOT_TOKEN, CHAT_ID, APP_API_KEY } = process.env;
if (!BOT_TOKEN || !CHAT_ID || !APP_API_KEY) {
  console.error("Missing BOT_TOKEN, CHAT_ID or APP_API_KEY in backend/.env");
  process.exit(1);
}
const app = express();
app.use(express.json({ limit: "2mb" }));
const DATA = path.resolve("data");
const UPLOADS = path.resolve("uploads");
fs.mkdirSync(DATA, { recursive: true });
fs.mkdirSync(UPLOADS, { recursive: true });
const DB = path.join(DATA, "files.json");
const readDb = () => fs.existsSync(DB) ? JSON.parse(fs.readFileSync(DB, "utf8")) : [];
const writeDb = (rows) => fs.writeFileSync(DB, JSON.stringify(rows, null, 2));
const upload = multer({ dest: UPLOADS, limits: { fileSize: 45 * 1024 * 1024 } });
const apiAuth = (req,res,next) => {
  if (req.header("x-api-key") !== APP_API_KEY) return res.status(401).json({error:"Unauthorized"});
  next();
};
const tg = async (method, body) => {
  const r = await fetch(`https://api.telegram.org/bot${BOT_TOKEN}/${method}`, {
    method:"POST", headers:{"content-type":"application/json"}, body:JSON.stringify(body)
  });
  return r.json();
};
const sendText = (chat_id, text) => tg("sendMessage", {chat_id, text});
const allowed = (id) => String(id) === String(CHAT_ID);

app.get("/health", (_req,res) => res.json({ok:true, version:"0.2.0"}));
app.post("/api/index", apiAuth, upload.single("file"), (req,res) => {
  try {
    const meta = JSON.parse(req.body.meta || "{}");
    if (!req.file || !meta.name) return res.status(400).json({error:"file and meta.name required"});
    const id = crypto.randomUUID().replaceAll("-","").slice(0,12);
    const ext = path.extname(meta.name).slice(0,12);
    const dest = path.join(UPLOADS, id + ext);
    fs.renameSync(req.file.path, dest);
    const rows = readDb();
    rows.unshift({id, name:path.basename(meta.name), mime:meta.mime || req.file.mimetype,
      size:req.file.size, createdAt:meta.createdAt || Date.now(), path:dest});
    writeDb(rows);
    res.json({ok:true,id});
  } catch(e) { res.status(500).json({error:"index upload failed"}); }
});

app.post("/api/telegram-webhook", (_req,res) => res.sendStatus(200));

async function handleUpdate(update) {
  const msg = update.message;
  if (!msg?.text) return;
  const chatId = msg.chat.id;
  if (!allowed(chatId)) { await sendText(chatId, "ဒီ Bot ကို အသုံးပြုခွင့်မရှိပါ။"); return; }
  const [cmd, ...rest] = msg.text.trim().split(/\s+/);
  const arg = rest.join(" ");
  const rows = readDb();
  if (cmd === "/start" || cmd === "/help") {
    await sendText(chatId, "MyPocket AI v0.2\\n/photos — synced photos\\n/recent — recent files\\n/get ID — retrieve a photo\\n/status — backend status");
  } else if (cmd === "/status") {
    await sendText(chatId, `MyPocket AI Backend is online. Synced files: ${rows.length}`);
  } else if (cmd === "/photos" || cmd === "/recent") {
    if (!rows.length) { await sendText(chatId, "ဖုန်းမှ ဓာတ်ပုံ Sync မလုပ်ရသေးပါ။ App ကိုဖွင့်ပြီး Sync Photos ကိုနှိပ်ပါ။"); return; }
    const list = rows.slice(0,30).map(x => `${x.id} — ${x.name}`).join("\n");
    await sendText(chatId, `Synced photos (latest first):\n${list}\n\n/get ID ဖြင့် ပြန်ယူနိုင်ပါတယ်။`);
  } else if (cmd === "/get") {
    const item = rows.find(x => x.id === arg);
    if (!item || !fs.existsSync(item.path)) { await sendText(chatId, "File ID မတွေ့ပါ။ /photos ဖြင့် ID ကိုစစ်ပါ။"); return; }
    const form = new FormData();
    form.append("chat_id", String(chatId));
    form.append("document", new Blob([fs.readFileSync(item.path)], {type:item.mime || "application/octet-stream"}), item.name);
    const r = await fetch(`https://api.telegram.org/bot${BOT_TOKEN}/sendDocument`, {method:"POST", body:form});
    if (!r.ok) await sendText(chatId, "ဖိုင်ပို့ရာတွင် အမှားဖြစ်နေပါတယ်။");
  } else if (cmd === "/notes" || cmd === "/docs" || cmd === "/search") {
    await sendText(chatId, "ဒီ feature ကို နောက်အဆင့်တွင် Notes/Documents indexing နှင့် ချိတ်ဆက်ပေးပါမည်။ ယခု version တွင် synced photos ကိုသာ အသုံးပြုနိုင်ပါသည်။");
  } else {
    await sendText(chatId, "မသိသော command ဖြစ်ပါတယ်။ /help ကိုနှိပ်ပါ။");
  }
}

// Simple long polling loop. Run one backend instance only.
let offset = 0;
async function poll() {
  while (true) {
    try {
      const r = await fetch(`https://api.telegram.org/bot${BOT_TOKEN}/getUpdates?timeout=25&offset=${offset}`);
      const data = await r.json();
      if (data.ok) for (const u of data.result) {
        offset = u.update_id + 1;
        await handleUpdate(u);
      }
    } catch (e) { console.error("Telegram polling error:", e.message); await new Promise(r=>setTimeout(r,3000)); }
  }
}
const port = Number(process.env.PORT || 3000);
app.listen(port, () => console.log(`MyPocket AI backend listening on ${port}`));
poll();
