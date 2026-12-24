# اتوماسیون امن کلیدها (Secrets)، ساخت APK / AAB و امضای ریلیز

این پروژه از **Firebase AI Logic + App Check** استفاده می‌کند و به هیچ **GEMINI_API_KEY** سمت کلاینت نیاز ندارد (به همین دلیل نباید `GEMINI_API_KEY` در `.env.example` یا `BuildConfig` قرار بگیرد).

## فایل‌های اتوماسیون
- `.github/workflows/android-release.yml` — پایپ‌لاین خودکار GitHub Actions شامل:
  - اسکن خودکار امنیت کلیدها و فایل‌های حساس (`check-secrets.sh`) روی هر Push، PR و Tag
  - تزریق امن Secretهای اختیاری (`ENV_FILE_BASE64`، `GOOGLE_SERVICES_JSON_BASE64`، `RECAPTCHA_SITE_KEY`) تنها در بیلدهای غیر-PR
  - ساخت **APK** و **AAB** امضاشده با کلید ریلیز، تأیید امضا (`apksigner` / `jarsigner`) و تولید `SHA256SUMS.txt`
  - پاک‌سازی کامل و امن (`shred`) فایل‌های موقت keystore و `.env` در پایان اجرا (`if: always()`)
  - آپلود Artifact و انتشار خودکار **GitHub Release** هنگام زدن تگ `v*`
- `scripts/check-secrets.sh` — بررسی خودکار `.gitignore`، عدم Track شدن فایل‌های حساس، نبود کلید هاردکدشده، خواندن رمزهای امضا از متغیر محیطی و سلامت پیکربندی Firebase/App Check.
- `scripts/generate-upload-key.sh` — ساخت یک‌باره کلید آپلود (`my-upload-key.jks` با alias `upload`)، نمایش اثر انگشت SHA-1/SHA-256 و چاپ مقدار Base64.
- `scripts/setup-github-secrets.sh` — ثبت یک‌دست و امن تمام Secretها در GitHub با ابزار `gh` بدون نمایش یا ذخیره رمز در تاریخچه ترمینال.
- `scripts/build-release.sh` — اجرای اسکن امنیت + ساخت و امضای محلی APK و AAB در پوشه `dist/`.

## راه‌اندازی بدون نیاز به کامپیوتر و ترمینال (مناسب موبایل)
- در خود **AI Studio** از منوی تنظیمات/خروجی می‌توانید مستقیم **APK / AAB** را بدون هیچ دستور ترمینال دریافت کنید.
- در **GitHub Actions** حالت پیش‌فرض `auto` فعال است: اگر هنوز کلید ریلیز را اضافه نکرده باشید، با هر Push روی `main` یا زدن دکمه **Run workflow** در مرورگر گوشی، ابتدا اسکن امنیتی انجام می‌شود و سپس یک **APK قابل نصب** امن و بدون نیاز به Secret برای دانلود ساخته می‌شود؛ و هر زمان ۳ Secret امضای ریلیز را اضافه کنید، خودکار **Release APK + AAB** امضاشده تولید و تأیید می‌شود.

## راه‌اندازی کلید امضای ریلیز (اختیاری — یک‌بار برای انتشار در گوگل‌پلی)
```bash
chmod +x scripts/*.sh
./scripts/generate-upload-key.sh
./scripts/setup-github-secrets.sh
```
این اسکریپت این موارد را امن به **GitHub → Settings → Secrets and variables → Actions** منتقل می‌کند:
- **اجباری برای امضای ریلیز:** `UPLOAD_KEYSTORE_BASE64`، `STORE_PASSWORD`، `KEY_PASSWORD`
- **اختیاری برای محیط/APIهای غیر-Gemini آینده:** `ENV_FILE_BASE64` (در محیط AI Studio نیز از پنل **Secrets** استفاده کنید و نام متغیرها را در `.env.example` بگذارید)
- **اختیاری برای Firebase:** `GOOGLE_SERVICES_JSON_BASE64` و `RECAPTCHA_SITE_KEY`

## ساخت خودکار
- **ابری (GitHub Actions):** Push روی `main` یا زدن تگ نسخه (`git tag v1.0.0 && git push origin v1.0.0`) یا اجرای دستی از تب **Actions**.
- **محلی:**
  ```bash
  export STORE_PASSWORD="your-store-password"
  export KEY_PASSWORD="your-key-password"
  ./scripts/build-release.sh
  ```

## هشدار امنیتی برای کلیدهای API شخص ثالث و Firebase
- برای نسخه Release، اثر انگشت **SHA-1** و **SHA-256** کلید آپلود (و کلید Google Play App Signing در صورت فعال بودن) را در کنسول Firebase ثبت کنید.
- اگر در آینده کلید API شخص ثالث (غیر از Firebase AI Logic) در `.env` / `BuildConfig` اضافه کردید، فایل APK را به‌صورت عمومی منتشر نکنید، زیرا فایل APK قابل دیکامپایل است و در نسخه نهایی (Production) باید از پروکسی سمت سرور استفاده شود.
