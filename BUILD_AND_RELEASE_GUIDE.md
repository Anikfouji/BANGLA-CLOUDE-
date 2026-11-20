# LIFEMATE CLOUD — Android Studio, Debug APK & Release APK গাইড (Bilingual Guide)

**Developer:** Anik Das | **App Name:** LIFEMATE CLOUD  
**Application ID:** `com.aistudio.lifematecloud.kxmpzq` | **Min SDK:** 24 | **Target/Compile SDK:** 36  

---

## ১. প্রজেক্ট আর্কিটেকচার সম্পর্কে গুরুত্বপূর্ণ তথ্য (Project Overview)

আপনার **LIFEMATE CLOUD** অ্যাপটি ইতোমধ্যেই একটি **১০০% নেটিভ Kotlin ও Jetpack Compose Android Studio প্রজেক্ট**।  
এটি কোনো সাধারণ HTML/CSS/JS ওয়েব অ্যাপ নয়, তাই এখানে **Capacitor বা WebView-এর প্রয়োজন নেই**। নেটিভ Kotlin ব্যবহার করার কারণে আপনার অ্যাপের সব উন্নত ফিচার সরাসরি কাজ করে:

- **Neumorphic UI (Light Ice-Blue + Dark Mode)** এবং **বাংলা / English / हिन्दी** সম্পূর্ণ মাল্টি-ল্যাঙ্গুয়েজ সিস্টেম
- **Firebase Authentication (Google Sign-In via Credential Manager)** ও **Cloud Firestore** রিয়েল-টাইম সিঙ্ক ও সিকিউরিটি রুলস
- **Hardware Android Keystore AES-256-GCM Private Vault**, PBKDF2 PIN ও Biometric লক
- **FAST SHARE (Wi-Fi LAN P2P)** — `NsdManager` + TCP সকেট ট্রান্সফার + `CameraX` / `ML Kit` / `ZXing` QR পেয়ারিং
- **Native Media3 ExoPlayer**, `PdfRenderer` PDF ভিউয়ার, `StatFs` স্টোরেজ অ্যানালিটিক্স ও জিরো-পারমিশন Android Photo Picker

> **English Note:** LIFEMATE CLOUD is already a full native Kotlin + Jetpack Compose Android Studio project (`gradle 9.3.1`, `AGP 9.1.1`, `Kotlin 2.2.10`). Wrapping it with Capacitor/HTML is unnecessary and would break hardware-backed keystore encryption, LAN NSD sockets, `BiometricPrompt`, and `PdfRenderer`.

---

## ২. ডাউনলোড ও তৈরি করার দুটি সহজ উপায় (Two Ways to Get Your Project & APK)

### উপায় A: সরাসরি AI Studio থেকে APK / ZIP ডাউনলোড (Fastest Way)
1. Google AI Studio-র উপরের ডানদিকের **Settings / Export** মেনু খুলুন।
2. **Generate APK / AAB** বেছে নিয়ে সরাসরি ইনস্টলযোগ্য APK তৈরি করুন, অথবা **Export Project as ZIP** ক্লিক করে পুরো প্রজেক্ট নামান।
3. প্রজেক্ট রুট ফোল্ডারেও একটি পরিষ্কার প্যাকেজ **`LIFEMATE_CLOUD_Android_Project.zip`** প্রস্তুত রয়েছে এবং **`.build-outputs/app-debug.apk`**-এ বিল্ডকৃত Debug APK রয়েছে।

### উপায় B: Android Studio-তে ZIP ওপেন করে APK Build করা (Local Build)
1. **`LIFEMATE_CLOUD_Android_Project.zip`** ফাইলটি আপনার কম্পিউটারে Extract (Unzip) করুন।
2. **Android Studio** (Ladybug / Meerkat বা সর্বশেষ ভার্সন, অন্তত JDK 17 বা JDK 21) ওপেন করুন।
3. **File > Open...** ক্লিক করে Extract করা ফোল্ডারটি সিলেক্ট করুন।
4. Android Studio স্বয়ংক্রিয়ভাবে `gradle/wrapper/gradle-wrapper.properties` থেকে **Gradle 9.3.1** সিঙ্ক করবে।  
   *(যদি টার্মিনাল থেকে `gradlew` চালাতে চান এবং Gradle installed থাকে, তবে একবার `gradle wrapper` চালিয়ে নিলেই `gradlew` তৈরি হয়ে যাবে।)*

---

## ৩. ফোনে Google Sign-In ও Firebase সচল রাখার জরুরি সেটআপ (Firebase SHA Setup)

প্রজেক্টে `app/google-services.json` এবং `firestore.rules` ইতোমধ্যেই যুক্ত আছে। তবে আপনি যখন আপনার নিজস্ব কম্পিউটারের **Debug Keystore** বা নতুন **Release Upload Keystore** দিয়ে APK সাইন করে ফোনে ইনস্টল করবেন, তখন Google Sign-In (`CredentialManager`) কাজ করার জন্য Keystore-এর **SHA-1** ও **SHA-256** ফিঙ্গারপ্রিন্ট Firebase Console-এ যোগ করতে হবে:

1. Android Studio-র ডানপাশের **Gradle** ট্যাব থেকে `LIFEMATE CLOUD > app > Tasks > android > signingReport` চালান *(অথবা টার্মিনালে `keytool -list -v -keystore <your-keystore-path> -alias <alias>` চালান)*।
2. প্রাপ্ত **SHA-1** ও **SHA-256** কপি করুন।
3. **Firebase Console** (`sample-firebase-ai-app-7a672`) → **Project Settings** → **Your Apps (`com.aistudio.lifematecloud.kxmpzq`)** → **Add Fingerprint** এ গিয়ে SHA-1 এবং SHA-256 যোগ করুন।
4. নতুন **`google-services.json`** ডাউনলোড করে `app/google-services.json` ফাইলটি রিপ্লেস করুন।

> **English Note:** Without registering your local debug or release keystore SHA-1/SHA-256 in Firebase Console, Google Sign-In via Credential Manager may fail with a developer configuration error on a physical phone.

---

## ৪. Debug APK তৈরি করার পদ্ধতি (How to Build a Debug APK)

নিজের ফোনে দ্রুত সব ফিচার টেস্ট করার জন্য **Debug APK** তৈরি করুন:

### পদ্ধতি ১ — Android Studio মেনু থেকে (UI):
1. প্রজেক্ট সিঙ্ক শেষ হলে উপরের মেনু থেকে **Build > Build App(s) / APK(s) > Build APK(s)** ক্লিক করুন।
2. বিল্ড শেষ হলে নিচের ডানদিকের নোটিফিকেশনে **locate** লিংকে ক্লিক করুন।
3. আপনার Debug APK পাওয়া যাবে:  
   `app/build/outputs/apk/debug/app-debug.apk`

### পদ্ধতি ২ — টার্মিনাল / কমান্ড লাইন থেকে (CLI):
```bash
# If Gradle is installed globally:
gradle :app:assembleDebug

# Or if using Gradle Wrapper after running `gradle wrapper`:
./gradlew :app:assembleDebug
```

---

## ৫. Release APK ও App Bundle (AAB) তৈরি করার পদ্ধতি (How to Build a Release APK)

বন্ধুদের সাথে শেয়ার করতে বা **Google Play Store**-এ পাবলিশ করতে ডিজিটালি সাইন করা **Release APK / AAB** প্রয়োজন:

### পদ্ধতি ১ — Android Studio Wizard (সবচেয়ে নিরাপদ ও সহজ):
1. উপরের মেনু থেকে **Build > Generate Signed App Bundle / APK...** সিলেক্ট করুন।
2. ফোনে সরাসরি ইনস্টলের জন্য **APK** বেছে নিন *(Play Store আপলোডের জন্য **Android App Bundle** বেছে নিন)* এবং **Next** চাপুন।
3. প্রথমবার হলে **Create new...** ক্লিক করে একটি `.jks` Keystore তৈরি করুন:
   - **Key store path:** নিরাপদ জায়গায় সেভ করুন (যেমন `lifemate-release-key.jks`) — **এই ফাইল ও পাসওয়ার্ড কখনো হারাবেন না!**
   - **Key alias:** `upload` *(বা আপনার পছন্দের নাম)*
   - **Password & Validity:** শক্তিশালী পাসওয়ার্ড ও কমপক্ষে 25 বছর validity দিন।
4. **Next** ক্লিক করে Build Variant হিসেবে **`release`** সিলেক্ট করুন এবং **Create / Finish** চাপুন।
5. তৈরি হওয়া Release APK পাওয়া যাবে:  
   `app/build/outputs/apk/release/app-release.apk`

### পদ্ধতি ২ — Gradle Environment Variables দিয়ে CLI থেকে:
`app/build.gradle.kts`-এ থাকা `release` signingConfig নিচের Environment Variables থেকে Keystore পড়ে নেয়:

```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your_store_password"
export KEY_PASSWORD="your_key_password"

gradle :app:assembleRelease
# Play Store AAB এর জন্য:
gradle :app:bundleRelease
```

> **ProGuard / R8 Notice:** Release বিল্ডের জন্য `app/proguard-rules.pro` ফাইলে Firebase Firestore মডেল, Credential Manager, ZXing, ML Kit, Media3 এবং Biometric ক্লাসের জন্য নিরাপদ Keep Rules ইতোমধ্যেই যোগ করা আছে।

---

## ৬. ফোনে APK ইনস্টল করার পদ্ধতি (How to Install on Your Android Phone)

### উপায় ১ — ফোনে সরাসরি APK কপি করে ইনস্টল (Sideload):
1. USB কেবল, Google Drive বা পিসির মাধ্যমে `app-debug.apk` বা `app-release.apk` ফোনে নিন।
2. ফোনের ফাইল ম্যানেজার থেকে APK ফাইলে ট্যাপ করুন।
3. **Install unknown apps / অজানা উৎস থেকে ইনস্টল** অনুমতি চাইলে **Allow** দিন।
4. **Install** চাপুন এবং ইনস্টল শেষে **Open** করুন।

### উপায় ২ — USB Debugging দিয়ে ADB ইনস্টল:
1. ফোনের **Settings > About phone > Build number** এ ৭ বার ট্যাপ করে **Developer options** চালু করুন এবং **USB debugging** অন করুন।
2. USB কেবলে পিসির সাথে যুক্ত করে টার্মিনালে চালান:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
*(Note: Play Protect যদি Debug APK ইনস্টল করার সময় "Unrecognized developer" সতর্কতা দেখায়, তবে টেস্টের জন্য **More details > Install anyway** চাপুন; Release signed APK বা Play Store বিল্ডে এই সতর্কতা কম আসে।)*
