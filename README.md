# سبح — سبحة رقمية لأندرويد

تطبيق أندرويد أصلي بعداد تسبيح، مبني بـ Kotlin وJetpack Compose.

## وين الكود

المشروع كله جوه مجلد اسمه `chrome-plugin-chrome-openai-bundled-file/`. الاسم ده
أثر من طريقة إنشاء المشروع، مالوش علاقة بالتطبيق. افتح **المجلد الداخلي** ده في
Android Studio، مش جذر المستودع.

```
chrome-plugin-chrome-openai-bundled-file/
  app/src/main/java/com/tasbeeh/app/   كود التطبيق (MainActivity, ViewModel, الثيمات, الاهتزاز, الإعلانات)
  app/build.gradle.kts                 إعدادات التطبيق: compileSdk 35، minSdk 26، versionCode 1، versionName 1.0.0
  build.gradle.kts, settings.gradle.kts
  gradlew, gradle/wrapper/             الـ wrapper
  README.md                            تفاصيل الميزات وقيد أزرار الصوت
```

## البناء

```bash
cd chrome-plugin-chrome-openai-bundled-file
./gradlew assembleDebug      # الناتج في app/build/outputs/apk/debug/
```

أو من Android Studio: افتح المجلد الداخلي، استنى مزامنة Gradle، وشغّل `app` على
هاتف أو محاكي Android 8.0 أو أحدث. أول بناء محتاج إنترنت عشان الـ wrapper
والـ dependencies.

## ملاحظات

- `.gradle-user-home/` كان فيه ملف جزئي لتحميل Gradle (`.zip.part` و`.lck`) متتبَّع
  في المستودع؛ اتشال في الفرع ده وبقى في `.gitignore`.
- الميزات، وقيد أزرار الصوت المهم، والخطوات المقترحة الجاية كلها في
  `chrome-plugin-chrome-openai-bundled-file/README.md`.
