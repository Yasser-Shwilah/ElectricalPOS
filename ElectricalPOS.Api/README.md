# ElectricalPOS.Api — الخادم المحلي وخادم Tailscale لتطبيق الأندرويد

خادم **ASP.NET Core (.NET 10)** يعمل على نفس كمبيوتر ويندوز 10/11 بجانب **SQL Server** (`ElectricalPOS_DB`) لربط برنامج اللابتوب بتطبيق الموبايل (`electrical_pos_compose`) عبر الشبكة المحلية **أو** عن بُعد بشكل مشفّر ومجاني عبر **Tailscale**.

## التشغيل داخل المحل (LAN بدون إنترنت — مجاني 100%)
1. عدّل `ConnectionStrings:DefaultConnection` في `appsettings.json` ليطابق اسم سيرفر SQL Server لديك.
2. **مهم أمنياً:** غيّر `Jwt:Key` إلى سلسلة سرية طويلة خاصة بك (أو اضبطها عبر متغير البيئة `Jwt__Key`).
3. شغّل السكربت (يفتح المنفذ `5000` تلقائياً ويعرض روابط الاتصال):
   ```powershell
   cd ElectricalPOS.Api
   .\start-tailscale-api.ps1 -ConfigureFirewall
   ```
   أو يدوياً:
   ```powershell
   dotnet run
   ```
4. افتح المنفذ `5000` في جدار حماية ويندوز (Windows Firewall) مرة واحدة (إذا لم تستخدم `-ConfigureFirewall`):
   ```powershell
   netsh advfirewall firewall add rule name="ElectricalPOS API" dir=in action=allow protocol=TCP localport=5000
   ```
5. أدخل عنوان Wi-Fi للكمبيوتر في إعدادات تطبيق الجوال:
   `http://192.168.1.XXX:5000`
6. واجهة اختبار الـ API (Swagger): `http://localhost:5000/swagger`
7. فحص الجاهزية وحالة قاعدة البيانات: `http://localhost:5000/api/health`

## الربط عن بُعد بين اللابتوب والجوال عبر Tailscale (مشفر ومجاني)
1. ثبّت **Tailscale** على:
   - كمبيوتر/لابتوب المحل (Windows).
   - جوال أندرويد (من Google Play).
2. سجّل الدخول إلى **نفس حساب Tailscale** على الجهازين (بدون فتح أي بورت في الراوتر!).
3. من الكمبيوتر اعرف عنوان Tailscale (يبدأ عادة بـ `100.x.y.z`):
   ```powershell
   tailscale ip -4
   ```
   أو استخدم اسم **MagicDNS** مثل: `http://shop-pc.tailnet-name.ts.net:5000`.
4. تأكد أن `start-tailscale-api.ps1` يعمل على الكمبيوتر.
5. في تطبيق الموبايل:
   - افتح **إعدادات الاتصال / السيرفر** (من شاشة الدخول أو من **المزيد ← إعدادات الاتصال**).
   - اختر وضع **Tailscale** وأدخل العنوان `http://100.x.y.z:5000`.
   - اضغط **اختبار الاتصال** للتحقق من سرعة الاستجابة (ms) وحالة اتصال SQL Server.
   - يمكنك حفظ عنوان **LAN** وعنوان **Tailscale** معاً والتبديل بينهما بنقرة واحدة عند دخولك أو خروجك من المحل.

## أمان مهم
- لا تشارك مفتاح `Jwt:Key` مع أي شخص.
- شبكة Tailscale مشفرة بـ WireGuard وتسمح فقط لأجهزتك المصرّح بها بالوصول إلى المنفذ `5000`.
- لتقييد الوصول داخل Tailscale فقط (أكثر أماناً)، يمكنك تفعيل قاعدة Firewall تسمح فقط بنطاق `100.64.0.0/10` والشبكة المحلية `192.168.0.0/16`:
  ```powershell
  netsh advfirewall firewall add rule name="ElectricalPOS API Tailscale" dir=in action=allow protocol=TCP localport=5000 remoteip=100.64.0.0/10,192.168.0.0/16
  ```

## المستشار الذكي الهجين (`/api/advisor/*`) — قراءة فقط

يعمل افتراضياً بوضع **`Local`** (تحليل حتمي دقيق 100% من SQL Server بدون إنترنت أو مفاتيح). لتفعيل صياغة ذكية اختيارية **مجانية** عبر متغيرات البيئة (تُحفظ على السيرفر فقط ولا تُرسل للتطبيق):

- **Ollama محلي على اللابتوب (خصوصية 100% أوفلاين):**
  ```powershell
  [Environment]::SetEnvironmentVariable("ADVISOR_PROVIDER", "Ollama", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_MODEL", "qwen2.5:3b", "User")
  ```
- **Google AI Studio (Gemini Free Tier):**
  ```powershell
  [Environment]::SetEnvironmentVariable("ADVISOR_PROVIDER", "Gemini", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_API_KEY", "YOUR_KEY_HERE", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_MODEL", "gemini-2.0-flash", "User")
  ```
- **Groq أو OpenRouter (متوافق مع OpenAI):**
  ```powershell
  [Environment]::SetEnvironmentVariable("ADVISOR_PROVIDER", "OpenAI", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_BASE_URL", "https://api.groq.com/openai/v1", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_API_KEY", "YOUR_KEY_HERE", "User")
  [Environment]::SetEnvironmentVariable("ADVISOR_MODEL", "llama-3.1-8b-instant", "User")
  ```

> **ملاحظة خصوصية:** لا تُرسل أسماء العملاء أو أرقام هواتفهم إلى أي خدمة سحابية؛ تُرسل مجاميع وأرقام مجهولة الهوية فقط، وفي حال انقطاع الإنترنت أو انتهاء الحصة المجانية يعود المستشار تلقائياً للإجابة المحلية الموثّقة.

