# Glyph Glass — Translucent Icon Pack

آیکون پک شیشه‌ای شفاف و بدون رنگ (Colorless Translucent Glass) با الگوی مینیمال **Nothing Icon Pack** که بدون تغییر شکل و لوگوی اصلی برنامه‌ها، افکت شفاف شیشه‌ای را اعمال می‌کند.

## ساخت خودکار APK با GitHub Actions

فایل `.github/workflows/build-apk.yml` آماده شده است و به صورت خودکار در هر `push` روی `main` / `master` یا اجرای دستی (`workflow_dispatch`):

1. تست‌های واحد و Robolectric را اجرا می‌کند.
2. فایل `debug.keystore` را از `debug.keystore.base64` بازیابی می‌کند.
3. نسخه قابل نصب **Debug APK** را می‌سازد و در بخش **Artifacts** با نام `GlyphGlass-debug-apk` قرار می‌دهد.

### دریافت فایل APK
1. تغییرات پروژه را به مخزن GitHub خود Push/Sync کنید.
2. در GitHub وارد تب **Actions** شوید و آخرین اجرا را باز کنید.
3. از پایین صفحه بخش **Artifacts** فایل **`GlyphGlass-debug-apk`** را دانلود و از حالت ZIP خارج کنید تا فایل `app-debug.apk` آماده نصب باشد.

### ساخت نسخه Release امضاشده (اختیاری)
اگر می‌خواهید خروجی **Release APK** هم خودکار ساخته شود، این سه مقدار را در **Settings → Secrets and variables → Actions** مخزن گیت‌هاب اضافه کنید:
- `KEYSTORE_BASE64`: محتوای Base64 فایل keystore (`my-upload-key.jks`)
- `STORE_PASSWORD`: رمز keystore
- `KEY_PASSWORD`: رمز کلید `upload`

با ارسال یک تگ نسخه مثل `v1.0.0` نیز فایل‌های APK به‌صورت خودکار در بخش **Releases** گیت‌هاب منتشر می‌شوند.
