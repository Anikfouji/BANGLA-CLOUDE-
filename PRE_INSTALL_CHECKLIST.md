# LIFEMATE CLOUD — প্রি-ইনস্টল ও রিয়েল-ডিভাইস ভেরিফিকেশন চেকলিস্ট (Verification Checklist)

ফোনে **Debug APK** বা **Release APK** ইনস্টল করার আগে এবং ইনস্টল করার পর প্রতিটি ফিচার সঠিকভাবে কাজ করছে কি না তা যাচাই করার জন্য এই চেকলিস্ট ব্যবহার করুন।

---

## A. প্রি-বিল্ড ও কনফিগারেশন যাচাই (Pre-Build Code & Config Checks)

- [ ] **App Identity:** App Name হলো `LIFEMATE CLOUD`, Application ID হলো `com.aistudio.lifematecloud.kxmpzq`, এবং Splash ও About স্ক্রিনে `Created by Anik Das` দেখাচ্ছে।
- [ ] **Firebase Config:** `app/google-services.json` বিদ্যমান এবং আপনার Debug/Release Keystore-এর **SHA-1 ও SHA-256** Firebase Console-এ যুক্ত করা হয়েছে।
- [ ] **Firestore Security Rules:** সর্বশেষ `firestore.rules` ডিপ্লয় করা হয়েছে (`firebase deploy --only firestore:rules` অথবা AI Studio ডিপ্লয়ের মাধ্যমে)।
- [ ] **Automated Tests Pass:** Android Studio বা টার্মিনালে `gradle :app:testDebugUnitTest` এবং Firebase Emulator Rules টেস্ট (`firestore.test.js`) ১০০% পাস হয়েছে।
- [ ] **Clean Build Success:** `app-debug.apk` বা `app-release.apk` কোনো এরর ছাড়াই বিল্ড হয়েছে এবং `app/proguard-rules.pro` অক্ষত আছে।

---

## B. ফোনে ইনস্টল করার পর ১০-দফা ফিচার টেস্টিং চেকলিস্ট (Real-Device Feature Checklist)

### ১. স্প্ল্যাশ স্ক্রিন, অনবোর্ডিং ও ভাষা পরিবর্তন (Splash, Onboarding & Multi-Language)
- [ ] অ্যাপ প্রথমবার ওপেন করলে অ্যানিমেটেড Splash স্ক্রিনে `LIFEMATE CLOUD`, ট্যাগলাইন (*Your Files. Your World. Your Control.*) এবং `Created by Anik Das` প্রদর্শিত হয়।
- [ ] Welcome স্ক্রিনে **বাংলা**, **English**, ও **हिन्दी** ভাষা নির্বাচন করা যায় এবং যে ভাষা বেছে নেওয়া হয়, সাথে সাথে পুরো অ্যাপ সেই ভাষায় রূপান্তরিত হয়।
- [ ] অ্যাপ বন্ধ করে পুনরায় খুললে ভাষা পছন্দ স্থায়ীভাবে মনে রাখে (দ্বিতীয়বার ভাষা জিজ্ঞেস করে না)।

### ২. লগইন ও ক্লাউড সিঙ্ক (Google Sign-In & Firestore Sync)
- [ ] **Google Sign-In** (Credential Manager) সঠিকভাবে অ্যাকাউন্ট নির্বাচন করে লগইন সম্পন্ন করে।
- [ ] লগইনের পর ইউজারের প্রোফাইল, ফাইল তালিকা, ফোল্ডার ও অ্যাক্টিভিটি **Firestore** থেকে লোড ও সিঙ্ক হয়।
- [ ] অন্য ইউজারের ডেটায় অ্যাক্সেস ব্লক থাকে (Zero-Trust Per-User Isolation)।

### ৩. হোম ড্যাশবোর্ড ও স্টোরেজ অ্যানালিটিক্স (Home Dashboard & Telemetry)
- [ ] ড্যাশবোর্ডে সফট **Neumorphic** কার্ড ডিজাইন ও **Light / Dark Mode** উভয় থিম নিখুঁতভাবে কাজ করে।
- [ ] সার্কুলার স্টোরেজ গেজ-এ আসল ডিভাইস ও ক্লাউড মেট্রিক্স (Total, Used, Available, Category Breakdown Bar) দেখা যায়।
- [ ] ৮টি শর্টকাট কার্ড (Upload, Photos, Videos, Documents, Audio, APK, ZIP/RAR, More), Quick Search, Notifications, Quick Access ও Recent Files কাজ করে।

### ৪. সেন্ট্রাল `+` হাব ও ফাইল আপলোড (Central Plus Hub)
- [ ] **Upload File**: কোনো ব্রড স্টোরেজ পারমিশন ছাড়াই Android Photo Picker / SAF দিয়ে ছবি, ভিডিও, PDF বা ডকুমেন্ট আপলোড করা যায়।
- [ ] **Upload Folder Tree**: পুরো ফোল্ডার একসাথে সিলেক্ট করে ইমপোর্ট করা যায়।
- [ ] **Create Folder / Create Note**: নতুন ফোল্ডার ও Text/Markdown নোট তৈরি হয়।
- [ ] **Scan QR / Share File**: QR স্ক্যানার ও শেয়ার ফ্লো সরাসরি চালু হয়।

### ৫. ফাইল ম্যানেজার ও টুলস (File Manager, ZIP & Cleanup Tools)
- [ ] **List / Grid View**, **Sort** (তারিখ, নাম, সাইজ) ও **Show Hidden Files** টগল কাজ করে।
- [ ] **Multi-Select** করে **Copy / Cut / Paste**, **Rename**, **Favorite**, এবং **Move to Trash** করা যায়।
- [ ] **ZIP Compress & Extract**: একাধিক ফাইল ZIP বানানো এবং ZIP আনজিপ করা যায়।
- [ ] **Recycle Bin**, **Duplicate Finder** (SHA-256 হ্যাশ দিয়ে) ও **Large Files Finder** সঠিকভাবে কাজ করে।

### ৬. ইন-অ্যাপ মিডিয়া ও ডকুমেন্ট ভিউয়ার (In-App Viewers)
- [ ] **Image Viewer**: ছবিতে Pinch-to-Zoom ও প্যান স্মুথভাবে কাজ করে।
- [ ] **Video & Audio Player (Media3 ExoPlayer)**: ভিডিও ও অডিও প্লে/পজ/সিক চলে।
- [ ] **PDF Viewer (`PdfRenderer`)**: পেজ বাই পেজ PDF পড়া যায়।
- [ ] **Text/Code Viewer & APK Inspector**: কোড/টেক্সট মনোস্পেস ফন্টে দেখা যায় এবং APK ফাইলের প্যাকেজ মেটাডেটা নিরাপদভাবে প্রদর্শিত হয়।

### ৭. প্রাইভেট ভল্ট ও অ্যাপ লক (Private Vault & Biometric/PIN Lock)
- [ ] ফাইল **Private Vault**-এ সরালে সেটি `AES-256-GCM` (Android Hardware Keystore) দিয়ে এনক্রিপ্ট হয় এবং আনলক করলে ডিক্রিপ্ট হয়ে দেখা যায়।
- [ ] Settings থেকে **PIN Lock** (PBKDF2) ও **Biometric Lock** চালু করলে অ্যাপ পুনরায় ওপেন করার সময় লক স্ক্রিন কাজ করে।

### ৮. FAST SHARE — Wi-Fi LAN হাই-স্পিড শেয়ারিং ও QR পেয়ারিং
- [ ] একই Wi-Fi বা হটস্পটে থাকা দুটি ফোনে অ্যাপ ওপেন করলে **Send / Receive** মোডে ডিভাইস একে অপরকে খুঁজে পায় (`NsdManager`)।
- [ ] **QR Code** স্ক্যান করে দ্রুত পেয়ার করা যায় (Camera permission runtime-এ চায়)।
- [ ] একাধিক ফাইল একসাথে পাঠালে রিয়েল-টাইম **Speed (MB/s)**, **Percentage (%)**, ও **ETA** দেখায়; **Pause, Resume, Retry, Cancel** এবং **Transfer History** কাজ করে।

### ৯. ক্লাউড শেয়ার লিংক (Expiring & Password-Protected Links)
- [ ] কোনো ফাইলের জন্য **Share Link** তৈরি করলে (মেয়াদ ও ঐচ্ছিক পাসওয়ার্ডসহ) Firestore-এ `/shared_links/{token}` সংরক্ষিত হয়।
- [ ] QR বা টোকেন স্ক্যান করলে পাসওয়ার্ড যাচাই করে শেয়ারকৃত ফাইলের তথ্য দেখায়।

### ১০. ২৩টি সেটিংস ও অ্যাকাউন্ট কন্ট্রোল (Settings & Workspace Backup)
- [ ] **JSON Workspace Backup & Restore** (SAF দিয়ে) ফাইল এক্সপোর্ট ও ইম্পোর্ট করে।
- [ ] **Connected Devices**, **Storage Reports**, **Clear Cache**, **Font Scale**, **Auto Sync / Wi-Fi Only** টগল, **About (Anik Das)**, **Sign Out**, ও **Delete Account** প্রতিটি অপশন ত্রুটিমুক্তভাবে কাজ করে।

---

## C. সাধারণ সমস্যার সমাধান (Quick Troubleshooting)

| সমস্যা (Issue) | কারণ ও সমাধান (Cause & Fix) |
|---|---|
| **Google Sign-In কাজ করছে না** | আপনার নতুন Debug/Release Keystore-এর SHA-1 ও SHA-256 Firebase Console-এ যোগ করে নতুন `google-services.json` অ্যাপে দিন। |
| **FAST SHARE ডিভাইস খুঁজে পাচ্ছে না** | উভয় ফোন একই Wi-Fi বা একটির Hotspot-এ যুক্ত থাকতে হবে এবং VPN বন্ধ রাখতে হবে। |
| **Camera QR Scanner খুলছে না** | Phone Settings > Apps > LIFEMATE CLOUD > Permissions থেকে Camera অনুমতি দিন। |
| **Release APK বিল্ডে ত্রুটি** | নিশ্চিত করুন `KEYSTORE_PATH`, `STORE_PASSWORD` ও `KEY_PASSWORD` সঠিক আছে অথবা Android Studio-র *Generate Signed Bundle / APK* ব্যবহার করুন। |
