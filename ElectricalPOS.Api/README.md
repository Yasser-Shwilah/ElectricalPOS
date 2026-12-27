# ElectricalPOS.Api — الخادم المحلي لتطبيق الأندرويد

خادم **ASP.NET Core (.NET 10)** مجاني يعمل على نفس كمبيوتر ويندوز 10 بجانب **SQL Server** (`ElectricalPOS_DB`).

## التشغيل داخل المحل (بدون إنترنت — مجاني 100%)
1. عدّل `ConnectionStrings:DefaultConnection` في `appsettings.json` ليطابق اسم سيرفر SQL Server لديك.
2. **مهم أمنياً:** غيّر `Jwt:Key` إلى سلسلة سرية طويلة خاصة بك.
3. شغّل الخادم:
   ```powershell
   cd ElectricalPOS.Api
   dotnet run
   ```
4. افتح المنفذ `5000` في جدار حماية ويندوز (Windows Firewall) مرة واحدة:
   ```powershell
   netsh advfirewall firewall add rule name="ElectricalPOS API" dir=in action=allow protocol=TCP localport=5000
   ```
5. اعرف عنوان IP للكمبيوتر عبر `ipconfig` ثم اكتبه في إعدادات تطبيق الجوال:
   `http://192.168.1.XXX:5000`
6. واجهة اختبار الـ API (Swagger): `http://localhost:5000/swagger`

## الوصول من خارج المحل (مجاني عبر Tailscale)
ثبّت **Tailscale** على كمبيوتر المحل وعلى جوال أندرويد واستخدم عنوان Tailscale الخاص بالكمبيوتر داخل التطبيق.
