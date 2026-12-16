# MyPocket AI v0.2 — Starter Project

ဒီ ZIP မှာ Android app source နဲ့ Telegram backend source ပါဝင်ပါတယ်။

## အရေးကြီး
- Telegram Bot Token နဲ့ Chat ID ကို Android app ထဲမှာ မထည့်ပါနှင့်။
- Token / Chat ID ကို `backend/.env` ထဲမှာသာ ထည့်ပါ။
- `backend/.env.example` ကို `.env` အဖြစ် copy လုပ်ပြီး တန်ဖိုးဖြည့်ပါ။
- `.env` ကို GitHub သို့မဟုတ် အခြားသူထံ မတင်ပါနှင့်။
- Backend ကို HTTPS ဖြင့် public server တစ်ခုတွင် deploy လုပ်ပြီးမှ Android app မှ ချိတ်ဆက်ပါ။
- Android app က Sync လုပ်ထားသော ဓာတ်ပုံများကိုသာ Telegram မှ ပြန်ယူနိုင်ပါမည်။ App မဖွင့်ထားချိန် ဖုန်းထဲရှိ ဖိုင်အသစ်များကို အလိုအလျောက်မမြင်နိုင်ပါ။

## 1) Bot Token / Chat ID ဘယ် folder မှာထည့်မလဲ?

`backend/.env` ဖိုင်ထဲမှာ ထည့်ပါ။

```env
BOT_TOKEN=123456:YOUR_TELEGRAM_BOT_TOKEN
CHAT_ID=123456789
APP_API_KEY=make-a-long-random-secret
PORT=3000
```

**Folder:** `MyPocketAI_v0.2/backend/`  
**File:** `.env`

`BOT_TOKEN` ကို BotFather မှရယူပါ။ `CHAT_ID` သည် ခွင့်ပြုထားသော Telegram user သို့မဟုတ် group ID ဖြစ်ရပါမည်။

## 2) Backend စတင်ရန်

Node.js 20+ လိုအပ်သည်။

```bash
cd backend
cp .env.example .env
npm install
npm start
```

Server ကို HTTPS ရရှိသော hosting ပေါ်တွင် deploy လုပ်ပါ။ Local computer မှာသာ run လုပ်ထားလျှင် ဖုန်းနှင့် Telegram က အင်တာနက်မှ ဝင်မရနိုင်ပါ။

## 3) Android app ချိတ်ဆက်ရန်

ဖိုင်ကိုဖွင့်ပါ။

`app/src/main/java/com/mypocketai/app/ServerConfig.kt`

အောက်ပါနှစ်ခုကို ပြင်ပါ။

- `BASE_URL` = Backend HTTPS URL (နောက်ဆုံးမှာ `/` မပါစေ)
- `APP_API_KEY` = backend/.env ထဲက `APP_API_KEY` နဲ့ တူညီရမည်

Android app ထဲတွင် Bot Token မပါဝင်ပါ။

## 4) Android APK Build

Android Studio မှာ project ကိုဖွင့်ပြီး Gradle Sync လုပ်ပါ။ `Build > Build Bundle(s) / APK(s) > Build APK(s)` ကိုရွေးပါ။

GitHub Actions workflow ကိုလည်း `.github/workflows/android.yml` ထဲမှာ ထည့်ပေးထားပါတယ်။

## 5) လက်ရှိ Starter မှာ ပါဝင်သောအရာများ

- Dark dashboard UI
- Media / Call / Ringtone / Alarm volume slider
- Android MediaStore မှ ဓာတ်ပုံစာရင်းဖတ်ခြင်း
- ဓာတ်ပုံ metadata နှင့် thumbnail မဟုတ်ဘဲ မူရင်းဖိုင် upload လုပ်ရန် Sync ခလုတ်
- Backend မှ `/start`, `/help`, `/status`, `/photos`, `/recent`, `/get ID` Telegram commands
- API key ဖြင့် app/backend authentication

## 6) ကန့်သတ်ချက်များနှင့် လုံခြုံရေး

- Android 11 တွင် Call volume ကို ဖုန်းခေါ်ဆိုမှုမရှိချိန်တွင် ပြောင်းလဲနိုင်မှုသည် ဖုန်း/ROM အလိုက် ကန့်သတ်နိုင်သည်။
- Android သည် active Foreground Service တစ်ခုအတွက် notification လိုအပ်သည်။ ထို့ကြောင့် ဒီ starter သည် notification ဖျောက်ရန် foreground service မသုံးဘဲ app ဖွင့်ထားစဉ် manual sync လုပ်သည်။ Background auto-sync မပါသေးပါ။
- Telegram bot သည် app မှ backend သို့ sync တင်ပြီးသော files များကိုသာ ပြန်ပို့နိုင်သည်။
- Notes/Documents indexing ကို နောက်အဆင့်တွင် SAF/Notes provider integration ဖြင့် ထပ်ဖြည့်ရမည်။
- ZIP ကို source starter အဖြစ် өгсөн; Android Studio/Gradle build ကို သင့် environment တွөрөစမ်းသပ်ပြီးမှ APK ထုတ်ပါ။
