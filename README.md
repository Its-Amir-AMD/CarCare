<!-- CarCare | مراقب ماشین | Project README -->

<div align="center">
  <img src="docs/brand/banner.svg" alt="CarCare | مراقب ماشین" width="100%">
  <br><br>
  <p><strong>مراقبت از خودرو، منظم و همیشه در دسترس</strong></p>
  <p>یک همراه آفلاین و فارسی برای مدیریت خودروها، ثبت سرویس‌ها، یادآوری موعدها و کنترل هزینه‌های نگهداری.</p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android">
    <img src="https://img.shields.io/badge/Min%20SDK-26%20%7C%20Android%208-3B82F6" alt="Android 8+">
    <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" alt="Java 17">
    <img src="https://img.shields.io/badge/Build-Gradle%208.7-02303A?logo=gradle&logoColor=white" alt="Gradle 8.7">
    <img src="https://img.shields.io/badge/Database-SQLite-0B6B93?logo=sqlite&logoColor=white" alt="SQLite">
    <img src="https://img.shields.io/badge/Network-Offline%20First-0F9D76" alt="Offline first">
    <img src="https://img.shields.io/badge/Language-Persian%20%7C%20RTL-334155" alt="Persian RTL">
  </p>

  <p>
    <a href="#-معرفی">معرفی</a> ·
    <a href="#-امکانات">امکانات</a> ·
    <a href="#-نمای-اپلیکیشن">نمای اپلیکیشن</a> ·
    <a href="#-ساخت-و-اجرا">ساخت و اجرا</a> ·
    <a href="#-حریم-خصوصی-و-نکات-مهم">حریم خصوصی</a>
  </p>
  <p>
    <a href="https://github.com/Its-Amir-AMD/CarCare">مخزن GitHub</a> ·
    <a href="https://github.com/Its-Amir-AMD/CarCare/issues">گزارش باگ و پیشنهاد</a>
  </p>
</div>

---

## 🚘 معرفی

**CarCare | مراقب ماشین** یک اپلیکیشن اندرویدی برای ثبت و پیگیری سرویس‌های دوره‌ای خودرو است. برنامه کمک می‌کند اطلاعات چند خودرو، سوابق تعویض روغن، تعمیرات و سرویس‌ها، هزینه‌ها و موعدهای بعدی در یک محل نگهداری شوند.

CarCare با تمرکز بر تجربه فارسی ساخته شده است: رابط راست‌چین، فونت وزیرمتن، تقویم شمسی و نمایش اعداد و مبالغ متناسب با تنظیمات کاربر. اطلاعات برنامه به‌صورت محلی روی دستگاه ذخیره می‌شوند و امکانات اصلی برای کارکردن به اینترنت نیاز ندارند.

| مشخصات | مقدار |
|:--|:--|
| نام | CarCare – مراقب ماشین |
| شناسه برنامه | `ir.carcare.app` |
| نسخه فعلی سورس | `1.0.0` · کد نسخه `1` |
| حداقل نسخه اندروید | Android 8.0 · API 26 |
| Target SDK | API 34 |
| زبان رابط | فارسی · RTL |
| تقویم | شمسی |
| ذخیره‌سازی | SQLite و SharedPreferences |
| اتصال اینترنت | برای امکانات اصلی لازم نیست |

## ✦ امکانات

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🚗 مدیریت چند خودرو</h3>
      افزودن، ویرایش و حذف خودرو، ثبت برند و مدل، تیپ، سال ساخت، پلاک، نوع سوخت، حجم موتور، کیلومتر فعلی و تصویر اختصاصی هر خودرو. امکان انتخاب خودروی فعال برای مشاهده اطلاعات همان خودرو در داشبورد وجود دارد.
    </td>
    <td width="50%" valign="top">
      <h3>🛢️ ثبت کامل تعویض روغن</h3>
      ثبت تاریخ و کیلومتر، برند و نام روغن، گرانروی، استاندارد، مقدار مصرف، وضعیت و برند فیلتر، هزینه روغن و فیلتر، اجرت، تعمیرگاه، توضیحات و تصویر فاکتور.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🧰 ثبت سایر سرویس‌ها</h3>
      فیلتر هوا و کابین، فیلتر بنزین، لنت و دیسک ترمز، روغن گیربکس، ضدیخ، شمع، تسمه تایم، باتری، کولر، لاستیک، جلوبندی و سرویس دلخواه.
    </td>
    <td width="50%" valign="top">
      <h3>🔔 یادآورهای هوشمند</h3>
      محاسبه موعد بعدی بر اساس تاریخ و/یا کیلومتر، تشخیص وضعیت مناسب، نزدیک موعد، موعد رسیده و عبور از موعد، به‌علاوه یادآورهای دستی برای بیمه، معاینه فنی، قطعات و موارد دلخواه.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📚 تاریخچه و سوابق</h3>
      نمایش یکپارچه تعویض روغن و سایر سرویس‌ها، فیلتر بر اساس خودرو و نوع سرویس، مرتب‌سازی بر اساس تاریخ، هزینه یا کیلومتر و مشاهده جزئیات هر سابقه.
    </td>
    <td width="50%" valign="top">
      <h3>📊 مدیریت هزینه‌ها</h3>
      مشاهده مجموع هزینه ماهانه، سالانه و کل، تفکیک هزینه روغن و فیلتر، اجرت و سایر سرویس‌ها، نمودار شش ماه اخیر و گزارش هزینه برای هر خودرو.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎨 تنظیمات شخصی‌سازی</h3>
      تم روشن، تاریک یا هماهنگ با سیستم، انتخاب تومان یا ریال، انتخاب کیلومتر یا مایل و مدیریت اعلان‌ها.
    </td>
    <td width="50%" valign="top">
      <h3>💾 پشتیبان‌گیری و بازیابی</h3>
      تهیه فایل JSON از اطلاعات خودروها، سوابق، یادآورها، تنظیمات و تصاویر؛ اعتبارسنجی فایل قبل از بازیابی و اعمال اطلاعات در یک تراکنش.
    </td>
  </tr>
</table>

## 📱 نمای اپلیکیشن

تصاویر زیر از فایل‌های پیش‌نمایش خود پروژه استفاده می‌کنند. برای دیدن هر تصویر در اندازه اصلی، روی آن کلیک کنید.

<table>
  <tr>
    <td align="center" width="50%">
      <a href="landing/assets/previews/preview-dashboard.png">
        <img src="landing/assets/previews/preview-dashboard.png" alt="پیش‌نمایش داشبورد CarCare" width="310">
      </a>
      <br><strong>داشبورد خودرو</strong>
      <br><sub>خودروی فعال، کیلومتر، وضعیت روغن، هشدارها و هزینه‌ها</sub>
    </td>
    <td align="center" width="50%">
      <a href="landing/assets/previews/preview-oil.png">
        <img src="landing/assets/previews/preview-oil.png" alt="پیش‌نمایش فرم تعویض روغن" width="310">
      </a>
      <br><strong>ثبت تعویض روغن</strong>
      <br><sub>ثبت جزئیات روغن و محاسبه خودکار سرویس بعدی</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <a href="landing/assets/previews/preview-reminders.png">
        <img src="landing/assets/previews/preview-reminders.png" alt="پیش‌نمایش یادآورها" width="310">
      </a>
      <br><strong>یادآورها و اعلان‌ها</strong>
      <br><sub>موعد سرویس‌های خودکار و یادآورهای شخصی</sub>
    </td>
    <td align="center" width="50%">
      <a href="landing/assets/previews/preview-expenses.png">
        <img src="landing/assets/previews/preview-expenses.png" alt="پیش‌نمایش مدیریت هزینه‌ها" width="310">
      </a>
      <br><strong>مدیریت هزینه‌ها</strong>
      <br><sub>گزارش ماهانه، نمودار شش‌ماهه و هزینه هر خودرو</sub>
    </td>
  </tr>
</table>

> **درباره تصاویر:** این فایل‌ها پیش‌نمایش‌های طراحی رابط با داده‌های نمونه هستند که در پوشه `landing/assets/previews/` نگهداری می‌شوند؛ اسکرین‌شات ثبت‌شده از گوشی فیزیکی نیستند.

## 🧠 منطق یادآوری سرویس

برای هر تعویض روغن یا سرویس می‌توان فاصله زمانی، فاصله کیلومتری یا هر دو را ثبت کرد. برنامه بر اساس تاریخ امروز و کیلومتر فعلی خودرو، وضعیت موعد را محاسبه می‌کند.

| وضعیت | معنی |
|:--|:--|
| بدون زمان‌بندی | برای آن سرویس موعدی تعریف نشده است |
| نیاز به کیلومتر | موعد کیلومتری وجود دارد، اما کیلومتر فعلی مشخص نیست |
| وضعیت مناسب | هنوز تا موعد سرویس فاصله وجود دارد |
| نزدیک به موعد | وارد محدوده یادآوری پیش از موعد شده است |
| رسیده به موعد | موعد زمانی یا کیلومتری فرا رسیده است |
| عبور از موعد | از یکی از محدودیت‌های تاریخ یا کیلومتر عبور شده است |

مقادیر اولیه فاصله سرویس‌ها فقط **پیشنهاد قابل ویرایش** هستند و توصیه قطعی سازنده خودرو محسوب نمی‌شوند. فاصله و نوع روغن مناسب را با دفترچه راهنمای همان خودرو تطبیق دهید.

## 🧱 فناوری و ساختار پروژه

| بخش | فناوری |
|:--|:--|
| زبان برنامه | Java 17 |
| پلتفرم | Android Native |
| رابط کاربری | AndroidX و Material Design 3 |
| پایگاه داده | SQLite · `SQLiteOpenHelper` |
| تنظیمات محلی | SharedPreferences |
| تاریخ شمسی | پیاده‌سازی داخلی Java |
| انتخاب تصویر | Android Storage Access Framework و AndroidX ExifInterface |
| زمان‌بندی یادآورها | AlarmManager و BroadcastReceiver |
| اعلان‌ها | Android Notification Channels |
| تست | JUnit 4 و Robolectric |
| سیستم ساخت | Gradle 8.7 و Android Gradle Plugin 8.5.2 |

### ساختار پوشه‌ها

```text
CarCare/
├── carcare-android/
│   ├── app/
│   │   ├── src/main/
│   │   │   ├── java/ir/carcare/app/
│   │   │   │   ├── MainActivity.java
│   │   │   │   ├── DashboardFragment.java
│   │   │   │   ├── CarsFragment.java
│   │   │   │   ├── OilFormFragment.java
│   │   │   │   ├── ServiceFormFragment.java
│   │   │   │   ├── HistoryFragment.java
│   │   │   │   ├── ExpensesFragment.java
│   │   │   │   ├── RemindersFragment.java
│   │   │   │   ├── SettingsFragment.java
│   │   │   │   ├── DbHelper.java
│   │   │   │   ├── JalaliDate.java
│   │   │   │   ├── ReminderLogic.java
│   │   │   │   └── BackupManager.java
│   │   │   └── res/                 # Layout، تم، رنگ و آیکون‌ها
│   │   └── src/test/                # تست‌های JUnit و Robolectric
│   ├── gradle/wrapper/
│   ├── gradlew
│   ├── gradlew.bat
│   └── build.gradle
├── landing/
│   ├── assets/previews/             # پیش‌نمایش‌های رابط
│   ├── assets/icon.svg
│   ├── index.html
│   ├── styles.css
│   ├── script.js
│   └── mockups.html
└── README.md
```

## 🚀 ساخت و اجرا

### پیش‌نیازها

- JDK 17
- Android Studio (برای بازکردن و مدیریت پروژه)
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0

Gradle Wrapper نسخه 8.7 و Android Gradle Plugin نسخه 8.5.2 همراه سورس هستند.

### روش اول: Android Studio

1. پوشه `carcare-android` را در Android Studio باز کنید.
2. مسیر Android SDK و JDK 17 را تنظیم کنید.
3. اجازه دهید Gradle Sync کامل شود.
4. از بخش Run برنامه را روی دستگاه یا شبیه‌ساز اجرا کنید.

### روش دوم: خط فرمان

ابتدا وارد پوشه پروژه اندروید شوید:

```bash
cd carcare-android
```

در صورت نیاز، فایل `local.properties` را در همین پوشه بسازید و مسیر Android SDK را در آن قرار دهید:

```properties
sdk.dir=C:/Users/YOUR_USER/AppData/Local/Android/Sdk
```

**Windows (CMD یا PowerShell):**

```bat
gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

**Linux / macOS:**

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

فایل APK نسخه Debug در این مسیر ساخته می‌شود:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### ساخت نسخه Release

```bash
./gradlew :app:assembleRelease
```

خروجی پیش‌فرض این فرمان یک APK **بدون امضا** است:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

برای انتشار یا نصب نسخه Release، APK باید با کلید امضای خودتان امضا شود. کلید خصوصی و رمز آن را در مخزن Git قرار ندهید.

## 🧪 تست‌ها

برای اجرای تست‌های واحد و تست سرتاسری:

```bash
./gradlew :app:testDebugUnitTest
```

- `JalaliDateTest`: تبدیل تاریخ میلادی و شمسی، سال کبیسه، طول ماه‌ها، افزودن روز و ماه و محاسبه فاصله تاریخ‌ها.
- `AppSmokeTest`: اجرای مسیرهای اصلی برنامه در محیط Robolectric، شامل تعامل با Activity و Fragmentها، پایگاه داده، پشتیبان‌گیری و اعلان‌ها.

تست‌های Robolectric روی محیط JVM اجرا می‌شوند و جای آزمایش نهایی APK روی گوشی فیزیکی را نمی‌گیرند.

## 🔐 حریم خصوصی و نکات مهم

- اطلاعات خودروها و سوابق در پایگاه داده محلی SQLite نگهداری می‌شوند.
- تنظیمات برنامه در SharedPreferences ذخیره می‌شوند.
- تصاویر انتخاب‌شده در فضای خصوصی اپلیکیشن نگهداری می‌شوند.
- برنامه مجوز اینترنت درخواست نمی‌کند و همگام‌سازی ابری در نسخه فعلی وجود ندارد.
- پشتیبان JSON می‌تواند شامل تصاویر رمزگذاری‌نشده به‌شکل Base64 باشد؛ فایل خروجی را در محل امن نگهداری کنید.
- بازیابی پشتیبان، داده‌های فعلی برنامه را جایگزین می‌کند؛ قبل از تأیید، نسخه پشتیبان فعلی خود را نگه دارید.
- حذف خودرو پس از تأیید، سوابق و یادآورهای وابسته به همان خودرو را نیز حذف می‌کند.
- در Android 13 و نسخه‌های جدیدتر، برای نمایش اعلان‌ها باید مجوز اعلان به برنامه داده شود.
- بررسی یادآورها به‌صورت روزانه و با AlarmManager غیردقیق زمان‌بندی می‌شود؛ سیستم‌عامل ممکن است اجرای آن را به‌دلیل مدیریت مصرف باتری کمی به تأخیر بیندازد.
- اگر برنامه را اجباراً متوقف کنید یا محدودیت شدید باتری روی آن اعمال شود، ممکن است یادآورها تا اجرای مجدد برنامه با تأخیر همراه شوند.

## 🧭 شروع سریع داخل برنامه

1. از بخش خودروها، خودروی خود را ثبت و به‌عنوان خودروی فعال انتخاب کنید.
2. کیلومتر فعلی خودرو را وارد کنید.
3. از داشبورد، فرم تعویض روغن یا ثبت سرویس را باز کنید.
4. مشخصات و هزینه‌ها را ثبت کنید و فاصله کیلومتری یا زمانی بعدی را متناسب با دفترچه خودرو تنظیم کنید.
5. از بخش یادآورها، مواردی مثل بیمه، معاینه فنی یا موعد تعویض قطعه را اضافه کنید.
6. از بخش هزینه‌ها سوابق مالی را بررسی کنید و از تنظیمات، پشتیبان تهیه کنید.

## 🤝 مشارکت و بازخورد

برای گزارش باگ، پیشنهاد قابلیت یا مشارکت در توسعه، از بخش [Issues](https://github.com/Its-Amir-AMD/CarCare/issues) استفاده کنید. برای ارسال تغییرات، مخزن را Fork کنید، تغییرات را در یک شاخه جداگانه انجام دهید و Pull Request بسازید.

---

<div align="center">
  <strong>CarCare | مراقب ماشین</strong>
  <br>
  <sub>برای اینکه سرویس بعدی، هیچ‌وقت از قلم نیفتد.</sub>
  <br><br>
  <a href="https://github.com/Its-Amir-AMD/CarCare">مشاهده مخزن در GitHub</a>
</div>
