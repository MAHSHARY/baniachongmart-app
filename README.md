# Baniachong Mart - Native Android App 🛒📱

বানিয়াচং মার্টের (https://baniachongmart.com/) জন্য তৈরি আধুনিক, ফুল নেটিভ অ্যান্ড্রয়েড ই-কমার্স অ্যাপ্লিকেশন।

## ⬇️ সরাসরি অ্যাপ ডাউনলোড (Direct APK Download)

* 👉 **[ডাউনলোড করুন: Baniachong Mart v1.3.2 (APK)](https://github.com/MAHSHARY/baniachongmart-app/releases/latest/download/BaniachongMart.apk)**
* অথবা [Releases পেজ](https://github.com/MAHSHARY/baniachongmart-app/releases) থেকে লেটেস্ট ভার্সন ডাউনলোড করুন।

---

## 🌟 প্রধান সুবিধাসমূহ (Key Features)

1. **রিয়েলটাইম WooCommerce ইন্টিগ্রেশন:**
   - সরাসরি `https://baniachongmart.com/wp-json/wc/store/v1/` থেকে পণ্যের তালিকা, ক্যাটাগরি, মূল্য এবং স্টক সংগ্রহ করে।
   - পণ্যের দাম ও মুদ্রা (৳ BDT) স্বয়ংক্রিয়ভাবে সাজানো।

2. **স্মার্ট অফলাইন ফলব্যাক সাপোর্ট (Offline Resilience):**
   - সার্ভার সাময়িক ডাউন থাকলেও বা ইন্টারনেট ধীরগতি হলেও অ্যাপ ক্র্যাশ না করে লোকাল ক্যাশ ও ডেমো ডাটা প্রদর্শন করে।

3. **হোমপেজ ও ক্যাটাগরি:**
   - ব্যানার ক্যারোসেল (হট অফার ও ডেলিভারি তথ্য)।
   - ক্যাটাগরি চিপস ও গ্রিড (Fruits, Grocery & Aromatics, Baby Care, Drinks, Appliance ইত্যাদি)।
   - ইনস্ট্যান্ট সার্চ বার।
   - পণ্যের কার্ডে এক ক্লিকে কার্টে যোগ করার বোতাম।

4. **পণ্যের বিস্তারিত পেজ (Product Details):**
   - ছবির হাই-রেজ ভিউয়ার।
   - স্টকে আছে কিনা তার লাইভ স্ট্যাটাস।
   - পণ্যের ওজন ও ভ্যারিয়েশন নির্বাচন।
   - পরিমাণ বাড়ানোর বোতাম (+ / -)।
   - "কার্টে রাখুন" এবং "এখনই কিনুন" বাটন।

5. **কার্ট ও বিল হিসাব (Cart Management):**
   - রিয়েলটাইম সাবটোটাল ও ডেলিভারি চার্জ (বানিয়াচংয়ের জন্য ৩০ টাকা)।
   - কার্ট থেকে আইটেম মুছে ফেলা ও পরিমাণ পরিবর্তন।

6. **চেকআউট ও ডেলিভারি (Checkout & Delivery):**
   - গ্রাহকের নাম ও মোবাইল নম্বর ভ্যালিডেশন।
   - বানিয়াচংয়ের ইউনিয়ন নির্বাচন (১নং উত্তর-পূর্ব, ২নং উত্তর-পশ্চিম, ৩নং দক্ষিণ-পূর্ব, ৪নং দক্ষিণ-পশ্চিম, কাগাপাশা, বড়ইউরি, খাগাউড়া ইত্যাদি)।
   - মূল্য পরিশোধ পদ্ধতি: **ক্যাশ অন ডেলিভারি (COD)** ও বিকাশ/নগদ।
   - অর্ডার নিশ্চিতকরণ ডায়ালগ ও আইডি জেনারেশন।

7. **যোগাযোগ ও হটলাইন:**
   - হটলাইন (01306-774455) সরাসরি ডায়াল সুবিধা।
   - হোয়াটসঅ্যাপে সরাসরি মেসেজ পাঠানোর লিঙ্ক।
   - ঠিকানা: বড় বাজার, বানিয়াচং, হবিগঞ্জ।

---

## 🛠️ প্রযুক্তি স্ট্যাক (Tech Stack)

* **Language:** Kotlin 2.0
* **UI Toolkit:** Jetpack Compose (Material 3)
* **Architecture:** Clean Architecture + MVVM + Repository Pattern
* **Networking:** Retrofit 2 + OkHttp 3 + Gson
* **Image Loading:** Coil 2 (Compose-optimized)
* **Asynchronous:** Kotlin Coroutines + StateFlow
* **Target SDK:** Android 16 (API 36), Min SDK: Android 7.0 (API 24)

---

## 🚀 কীভাবে অ্যান্ড্রয়েড স্টুডিওতে রান করবেন (How to Run)

1. **Android Studio** ওপেন করুন।
2. **Open** ক্লিক করে `BaniachongMart_App` ফোল্ডারটি নির্বাচন করুন।
3. Gradle Sync শেষ হওয়া পর্যন্ত অপেক্ষা করুন (সব ডিপেনডেন্সি স্বয়ংক্রিয়ভাবে ডাউনলোড হবে)।
4. একটি এমুলেটর চালান অথবা আপনার অ্যান্ড্রয়েড ফোন USB দিয়ে কানেক্ট করে **Run (Shift + F10)** চাপুন।

### কমান্ড লাইন থেকে APK তৈরি করার নিয়ম:
```bash
cd BaniachongMart_App
gradlew assembleDebug
```
APK ফাইলটি তৈরি হবে:
`app/build/outputs/apk/debug/app-debug.apk`

---

## ⚙️ কনফিগারেশন ফাইল
- স্টোর ও API সেটিংস পরিবর্তন করতে:
  `app/src/main/java/com/baniachongmart/app/data/api/ApiConstants.kt`
