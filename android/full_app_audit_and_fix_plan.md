# ফুল-অ্যাপ অডিট রিপোর্ট ও ধাপে ধাপে ফিক্স প্ল্যান

সম্পূর্ণ Android অ্যাপ (`android/app/src/main/`), Gradle কনফিগারেশন, এবং Firestore Rules বিশ্লেষণ করে **২৩টি বড় সমস্যা ও অসঙ্গতি** চিহ্নিত করা হয়েছে। নিরাপদ ও ঝুঁকিমুক্তভাবে সমাধানের জন্য পুরো কাজটিকে **৬টি প্রায়োরিটি ফেজে (Phase 1 – Phase 6)** ভাগ করা হয়েছে।

> [!IMPORTANT]
> এই রিপোর্টে **কোনো কোড এখনো পরিবর্তন করা হয়নি**। অনুমোদনের পর নির্বাচিত ফেজ অনুযায়ী ধাপে ধাপে ফিক্স বাস্তবায়ন করা হবে।

---

## সামগ্রিক ঝুঁকি ও অগ্রাধিকার (Executive Overview)

| ফেজ | ফোকাস এরিয়া | গুরুত্ব | ধরণ | স্ট্যাটাস |
| :--- | :--- | :---: | :--- | :---: |
| **Phase 1** | ক্র্যাশ, Play Policy, নেভিগেশন ও পেমেন্ট ব্লকার | 🔴 Critical | Android Client | ⏳ Pending |
| **Phase 2** | অ্যাডস পলিসি (AdMob/Meta), কুরআন কনটেন্ট ও পেইড ইউজার | 🔴 Critical | Android Client | ⏳ Pending |
| **Phase 3** | UI/থিম কনট্রাস্ট ও মাল্টি-ল্যাঙ্গুয়েজ অসঙ্গতি | 🟠 High | Android Client | ⏳ Pending |
| **Phase 4** | অডিও/TTS নির্ভরযোগ্যতা, মেমোরি লিক ও পারফরম্যান্স | 🟠 High | Android Client | ⏳ Pending |
| **Phase 5** | ব্যাকএন্ড ও সিকিউরিটি হার্ডেনিং (Firestore, Auth, Keystore) | 🔴 Critical | Client + Firebase Console / Functions | ⏳ Pending |
| **Phase 6** | অব্যবহৃত ফাইল ও ডেড কোড ক্লিনআপ | 🟡 Medium | Android Client | ⏳ Pending |

---

## Phase 1: ক্র্যাশ, Play Policy, নেভিগেশন ও পেমেন্ট ব্লকার (তৎক্ষণাৎ করণীয়)

### চিহ্নিত সমস্যা
1. **Settings ও Library স্ক্রিন অ্যাক্সেস করা যায় না (Google Play Policy ঝুঁকি):**
   - [AppNavigationDrawer.kt](app/src/main/java/com/gigabyte/bookstore/presentation/drawer/AppNavigationDrawer.kt) ড্রয়ারে **Settings** (থিম টগল ও Play Store বাধ্যতামূলক **Account Deletion**) এবং **Library / Communication Skills**-এর মেনু আইটেম রেন্ডার হয় না।
   - [SettingsScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/settings/SettingsScreen.kt)-এ `deleteAccount` ফেইল হলেও ইউজারকে সাফল্য দেখিয়ে সেশন ক্লিয়ার করে দেয়, এবং Delete Account `Card`-টি ভুলবশত Theme `Card`-এর ভেতরে নেস্ট করা আছে।
2. **PDF ভিউয়ারে রিসাইকেলড বিটম্যাপ ক্র্যাশ ও ফাইল-ডেসক্রিপ্টর লিক:**
   - [PdfPageMemoryCache.kt](app/src/main/java/com/gigabyte/bookstore/presentation/pdf/PdfPageMemoryCache.kt)-এর `LruCache.entryRemoved()` সরাসরি `oldValue.recycle()` কল করে যখন Compose/RenderThread ওই বিটম্যাপ ড্র করছে — ফলে `Canvas: trying to use a recycled bitmap` ক্র্যাশ হয়।
   - [PdfViewerScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/pdf/PdfViewerScreen.kt)-এ মেইন থ্রেডে `pdfRenderer?.close()` কল হয়ে IO রেন্ডারিংয়ের সাথে রেস-কন্ডিশন তৈরি করে এবং এরর হলে `PdfRenderer.Page` / `ParcelFileDescriptor` লিক হয়।
3. **পেমেন্ট স্ক্রিন সফট-লক (`৳১০০–৳২৯৯` ব্যালেন্সে Mega Bundle কেনা যায় না):**
   - [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt)-এ ইউজারের ওয়ালেট ব্যালেন্স `৳১০০` থেকে `৳২৯৯`-এর মধ্যে হলে এবং ইউজার `mega_bundle` (`৳৩০০`) সিলেক্ট করলে Mobile Banking অপশন লুকানো থাকে (`userBalance < 100.0`), আবার ওয়ালেট দিয়েও কিনতে পারে না (`hasSufficientBalance == false`) — ইউজার আটকে পড়ে।
4. **`payment_requests` ফিল্ড মিসম্যাচ (অ্যাডমিন প্যানেলে ভুয়া ফ্রড ওয়ার্নিং):**
   - [UserRepository.kt](app/src/main/java/com/gigabyte/bookstore/data/repository/UserRepository.kt)-এ ওয়ালেট/গিফট পারচেজ `"paymentMethod"` ও `"trxId"` লিখে, কিন্তু `getAllPaymentRequests` পড়ে `"method"` ও `"transactionId"` — ফলে [PaymentApprovalScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentApprovalScreen.kt)-এ TrxID ফাঁকা দেখিয়ে ভুয়া ফ্রড অ্যালার্ট দেয়।
5. **কোর্স → পেমেন্ট প্যাকেজ রাউটিং ও বান্ডেল ID মিসম্যাচ:**
   - [AppNavHost.kt](app/src/main/java/com/gigabyte/bookstore/presentation/navigation/AppNavHost.kt)-এ `coursePackageId` শুধু exact স্ট্রিং (`"english"`, `"japanese"`) ম্যাচ করে; `"en_standard_a1"`, `"jp_standard"`, `"ar_standard"` ইত্যাদি `null` হয়ে ডিফল্ট `audiobook_bundle`-এ চলে যায়।
   - `PartLessonsScreen` থেকে পেমেন্টে গেলে নির্দিষ্ট কোর্সের বদলে হার্ডকোডেড `"mega_bundle"` (`৳৩০০`) ওপেন হয়।
   - [AppPreferences.kt](app/src/main/java/com/gigabyte/bookstore/data/preferences/AppPreferences.kt)-এর `getCourseBundleId()`-এ `"jp*"`, `"zh*"`, `"de*"` মিস হয়ে `"english_course"` রিটার্ন করে।
   - [BookCategoriesViewModel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/categories/BookCategoriesViewModel.kt) `"audiobook_bundle"`-এর বদলে ডকুমেন্ট ID চেক করায় পেইড ইউজারদের কাছেও লক ব্যানার দেখায়।
6. **DeviceMismatch বাইপাস ও অসম্পূর্ণ সেশন ক্লিয়ার:**
   - [SyncViewModel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/sync/SyncViewModel.kt)-এ `DeviceMismatch` হলে `clearUserSession()` কল হয় না; আবার গেস্ট মোডে গেলে `isLoggedIn` ফ্ল্যাগ রিসেট না হওয়ায় ব্লকড অ্যাকাউন্ট বাইপাস করা সম্ভব।
   - [AppPreferences.kt](app/src/main/java/com/gigabyte/bookstore/data/preferences/AppPreferences.kt)-এর `clearUserSession()` পুরনো PII, বুকমার্ক ও ট্রায়াল ডেটা রেখে দেয়।

### সমাধান পরিকল্পনা
- [ ] ড্রয়ারে Settings, Library ও Communication Skills মেনু যুক্ত করা; [SettingsScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/settings/SettingsScreen.kt)-এর Card নেস্টিং ও `deleteAccount` এরর হ্যান্ডলিং ঠিক করা।
- [ ] [PdfPageMemoryCache.kt](app/src/main/java/com/gigabyte/bookstore/presentation/pdf/PdfPageMemoryCache.kt) থেকে `oldValue.recycle()` সরিয়ে নিরাপদ GC ব্যবহার করা; [PdfViewerScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/pdf/PdfViewerScreen.kt)-এ `Mutex`/লক ও `use {}` ব্লক দিয়ে রেন্ডারার ও FD ক্লোজ নিশ্চিত করা।
- [ ] [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt)-এ Mobile Banking হাইড করার শর্ত পরিবর্তন করে `!hasSufficientBalance` হলে (অর্থাৎ ওয়ালেট ব্যালেন্স সিলেক্টেড প্যাকেজের দামের কম হলে) Mobile Banking দৃশ্যমান রাখা।
- [ ] [UserRepository.kt](app/src/main/java/com/gigabyte/bookstore/data/repository/UserRepository.kt)-এ `method`/`paymentMethod` ও `transactionId`/`trxId` উভয় ফিল্ড ব্যাকওয়ার্ড-কম্প্যাটিবলভাবে রিড/রাইট করা।
- [ ] কোর্স-টু-প্যাকেজ ম্যাপিংয়ের জন্য একটি সেন্ট্রাল হেল্পার ফাংশন তৈরি করে [AppNavHost.kt](app/src/main/java/com/gigabyte/bookstore/presentation/navigation/AppNavHost.kt), [AppPreferences.kt](app/src/main/java/com/gigabyte/bookstore/data/preferences/AppPreferences.kt) ও [BookCategoriesViewModel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/categories/BookCategoriesViewModel.kt)-এ ব্যবহার করা।
- [ ] `DeviceMismatch` এবং Guest মোড এন্ট্রিতে `clearUserSession()` বাধ্যতামূলক করা এবং সব ইউজার-নির্দিষ্ট কী ক্লিয়ার করা।

---

## Phase 2: অ্যাডস পলিসি কমপ্লায়েন্স ও পেইড ইউজার কনসিস্টেন্সি

### চিহ্নিত সমস্যা
1. **Debug বিল্ডে প্রোডাকশন AdMob ID ও ব্যানারের ওপর ওভারলে (AdMob সাসপেনশন ঝুঁকি):**
   - [AdConfig.kt](app/src/main/java/com/gigabyte/bookstore/data/ads/AdConfig.kt)-এ Debug বিল্ডেও প্রোডাকশন Banner ও Rewarded ID ব্যবহৃত হচ্ছে।
   - [FacebookBannerAd.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/FacebookBannerAd.kt)-এ ব্যানার অ্যাডের ঠিক ওপরে `"Ad · বিজ্ঞাপন"` ওভারলে বসানো হয়েছে, যা AdMob পলিসি লঙ্ঘন করে।
2. **পবিত্র কুরআন কনটেন্টে এখনো ফুল-স্ক্রিন অ্যাড দেখায়:**
   - [TextReaderScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/reader/TextReaderScreen.kt)-এ Back ইন্টারস্টিশিয়ালে `isAdAllowed` চেক নেই এবং বই লোড হওয়ার আগেই ব্যানার লোড হয়।
   - [QuizScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/quiz/QuizScreen.kt) এবং [BookDetailsScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/bookdetails/BookDetailsScreen.kt)-এ কুরআন কনটেন্টে অ্যাড ব্লক করা হয়নি।
3. **পেইড ইউজারদের (যেকোনো কোর্স কিনলে) ব্যানার অ্যাড বন্ধ হয় না:**
   - [FacebookBannerAd.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/FacebookBannerAd.kt) শুধুমাত্র আংশিক স্ট্যাটিক চেক করে, `hasAnyCoursePurchased()` বা `StateFlow` রিঅ্যাক্টিভভাবে দেখে না।
4. **বটম-বারে বিশাল `300×250` ব্যানার ও নেভিগেশন বার ওভারল্যাপ:**
   - [CommunicationSkillScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/communication/CommunicationSkillScreen.kt) এবং [LiveTranslatorScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/translator/LiveTranslatorScreen.kt)-এ `AdSize.BANNER` পাস না করায় বটম-বারে `300×250` রেক্ট্যাঙ্গেল অ্যাড বসে যায় (এবং Meta ফলব্যাক সর্বত্র `RECTANGLE_HEIGHT_250` হার্ডকোড করে); `.navigationBarsPadding()` মিসিং।
5. **ব্যাক বাটন লক ও ভুয়া কয়েন রিওয়ার্ড টোস্ট:**
   - [SmartInterstitialAdManager.kt](app/src/main/java/com/gigabyte/bookstore/data/ads/SmartInterstitialAdManager.kt)-এ `isShowingAd == true` হলে `onAdClosed()` কল না হওয়ায় ব্যাক বাটনের `isNavigatingBack` স্থায়ীভাবে লক হয়ে যেতে পারে।
   - [QuizScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/quiz/QuizScreen.kt) ও [CourseSyllabusScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/syllabus/CourseSyllabusScreen.kt)-এ রিওয়ার্ড অ্যাডের পর `"2X / Daily Reward Coins"` টোস্ট দেখায় যদিও কোনো কয়েন সিস্টেম নেই (এমনকি `onError`-এও সাকসেস টোস্ট দেখায়)।

### সমাধান পরিকল্পনা
- [ ] [AdConfig.kt](app/src/main/java/com/gigabyte/bookstore/data/ads/AdConfig.kt)-এ `BuildConfig.DEBUG` হলে সব অ্যাডের জন্য অফিসিয়াল Google টেস্ট আইডি ব্যবহার করা।
- [ ] [FacebookBannerAd.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/FacebookBannerAd.kt) থেকে ওভারল্যাপিং লেবেল সরানো, রিঅ্যাক্টিভ `isAdFreeUser` (`isAdmin || isPaid || hasAnyCoursePurchased()`) চেক বসানো, এবং `adSize` অনুযায়ী সঠিক Meta ব্যানার সাইজ + `.navigationBarsPadding()` যুক্ত করা।
- [ ] কুরআন সংশ্লিষ্ট সব স্ক্রিনে (`TextReaderScreen`, `QuizScreen`, `BookDetailsScreen`, `AppOpenAdManager`) `isAdAllowedForContent` গার্ড নিশ্চিত করা।
- [ ] [SmartInterstitialAdManager.kt](app/src/main/java/com/gigabyte/bookstore/data/ads/SmartInterstitialAdManager.kt)-এ যেকোনো রিজেকশন/ডাবল-ট্রিগারে `onAdClosed()` গ্যারান্টি করা এবং ভুয়া কয়েন রিওয়ার্ড বাটন/টোস্ট সরানো বা সঠিক রিওয়ার্ড মেসেজে রূপান্তর করা।

---

## Phase 3: UI/থিম কনট্রাস্ট ও মাল্টি-ল্যাঙ্গুয়েজ অসঙ্গতি ফিক্স

### চিহ্নিত সমস্যা
1. **Light Mode স্ট্যাটাস বার ও AppBar আইকন পড়া যায় না:**
   - [MainActivity.kt](app/src/main/java/com/gigabyte/bookstore/MainActivity.kt)-এ `SystemBarStyle.auto` ব্যবহার করায় ডার্ক টিল (`#003830`) স্ট্যাটাস বারের ওপর কালো আইকন বসে।
   - [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt), [BookDetailsScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/bookdetails/BookDetailsScreen.kt), [PlayerScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/player/PlayerScreen.kt) ও [ReferAndEarnScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/referral/ReferAndEarnScreen.kt)-এ ডার্ক AppBar-এ লো-কনট্রাস্ট আইকন/স্পিনার রয়েছে।
2. **Dark Mode-এ অস্পষ্ট/অপঠনযোগ্য টেক্সট:**
   - [Color.kt](app/src/main/java/com/gigabyte/bookstore/ui/theme/Color.kt), [ModuleUnlockDialog.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/ModuleUnlockDialog.kt), [BookCategoriesScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/categories/BookCategoriesScreen.kt), [LessonScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/lesson/LessonScreen.kt), [BookDetailsScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/bookdetails/BookDetailsScreen.kt), [ReferAndEarnScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/referral/ReferAndEarnScreen.kt), [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt) এবং [LiveTranslatorScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/translator/LiveTranslatorScreen.kt)-এ হালকা ব্যাকগ্রাউন্ডে সাদা টেক্সট বা ডার্ক ব্যাকগ্রাউন্ডে গাঢ় টেক্সট।
3. **মাল্টি-ল্যাঙ্গুয়েজ কোর্সের ভুল লেবেল ও রাউটিং:**
   - [LastReadScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/lastread/LastReadScreen.kt) এবং [AppNavHost.kt](app/src/main/java/com/gigabyte/bookstore/presentation/navigation/AppNavHost.kt) সব কোর্সের লাস্ট লেসনকে `"🇬🇧 স্পোকেন ইংলিশ"` দেখায় এবং "সিলেবাস" বাটন সবসময় English Present Tense-এ পাঠায়।
   - [TranslatorModels.kt](app/src/main/java/com/gigabyte/bookstore/learning/domain/translator/TranslatorModels.kt)-এ আরবি লাইভ ট্রান্সলেটরের `itemIdPrefix` ভুল করে `"qr-"` দেওয়া আছে (`"ar-"` হওয়া উচিত)।
   - [LessonViewModel.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/lesson/LessonViewModel.kt) ও [LessonScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/lesson/LessonScreen.kt)-এ জাপানিজ, স্পোকেন আরবি ও কোরিয়ান ভয়েস ওয়ার্নিং মিসিং।
   - [QuizScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/quiz/QuizScreen.kt) ও [PartLessonsScreen.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/part/PartLessonsScreen.kt)-এ সব ভাষার জন্য `"সঠিক ইংরেজি বাক্যটি বেছে নিন"` / `"SPOKEN ENGLISH"` / `"A1 FOUNDATION"` হার্ডকোড করা।
   - [CountryFlagBackdrop.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/CountryFlagBackdrop.kt)-এ `"present"/"past"/"future"` টেন্সগুলো UK পতাকার বদলে `BUNDLE` ব্যাকড্রপ দেখায়।
4. **হার্ডকোডেড পুরনো ভার্সন ও মূল্য:**
   - ড্রয়ারে `v1.2`, [AboutUsDialog.kt](app/src/main/java/com/gigabyte/bookstore/presentation/drawer/AboutUsDialog.kt)-এ `1.2.0`, প্রাইসিং ডিফল্টে `1.5` (আসল ভার্সন `1.9`)।
   - [HomeScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/HomeScreen.kt)-এ `"১০০ টাকা"`, [PaymentApprovalScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentApprovalScreen.kt)-এ পুরনো বান্ডেল মূল্য, [BookUnlockDialog.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/BookUnlockDialog.kt)-এ অ্যাড আনলকে ভুল করে `"PDF ডাউনলোড"` লেখা, এবং `minWithdrawalAmount` হার্ডকোডেড `100.0`।

### সমাধান পরিকল্পনা
- [ ] [MainActivity.kt](app/src/main/java/com/gigabyte/bookstore/MainActivity.kt)-এ `SystemBarStyle.dark(...)` ব্যবহার এবং সব AppBar আইকন/স্পিনার সাদা/উচ্চ-কনট্রাস্ট করা।
- [ ] তালিকাভুক্ত স্ক্রিনগুলোতে হার্ডকোডেড কালার বদলে `MaterialTheme.colorScheme` (এবং নিরাপদ `onPrimary` / `onSurface` কনট্রাস্ট) ব্যবহার করা।
- [ ] `LastReadScreen`, `TranslatorModels`, `LessonScreen`, `QuizScreen`, `PartLessonsScreen` ও `CountryFlagBackdrop`-এ ডাইনামিক কোর্স আইডেন্টিটি ও ভাষা-ভিত্তিক টেক্সট/পতাকা যুক্ত করা।
- [ ] `BuildConfig.VERSION_NAME` এবং `AppPricingConfig` থেকে সব ভার্সন, প্রাইস, বোনাস ও মিনিমাম উইথড্রয়াল ডাইনামিক করা।

---

## Phase 4: অডিও/TTS নির্ভরযোগ্যতা, মেমোরি লিক ও মেইন-থ্রেড পারফরম্যান্স

### চিহ্নিত সমস্যা
1. **ডুপ্লিকেট `AppPreferences` ইনস্ট্যান্স (কুরআন কারী ও জাপানিজ জেন্ডার পরিবর্তন কাজ করে না):**
   - [TtsStepEngine.kt](app/src/main/java/com/gigabyte/bookstore/learning/domain/audio/TtsStepEngine.kt), [MultiLangAudioPlayer.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/alphabet/MultiLangAudioPlayer.kt) এবং [KanaAudioPlayer.kt](app/src/main/java/com/gigabyte/bookstore/learning/presentation/kana/KanaAudioPlayer.kt) আলাদা `AppPreferences(context)` তৈরি করায় অ্যাপ রিস্টার্ট না করা পর্যন্ত নতুন কারী বা ভয়েস জেন্ডার কার্যকর হয় না।
2. **ব্যাকগ্রাউন্ড অডিও ও ফোরগ্রাউন্ড সার্ভিস বাগ:**
   - [AudiobookForegroundService.kt](app/src/main/java/com/gigabyte/bookstore/service/AudiobookForegroundService.kt)-এ `ACTION_STOP` কল হলে `player?.pause()` আবার `ACTION_UPDATE` পাঠিয়ে ডিসমিসড নোটিফিকেশন পুনরুজ্জীবিত করে।
   - [MainActivity.kt](app/src/main/java/com/gigabyte/bookstore/MainActivity.kt)-এর `onStop()`-এ `app.player` ও `app.ttsManager` বন্ধ হলেও `app.lessonAudio` বন্ধ হয় না — ফলে ল্যাঙ্গুয়েজ/কুরআন লেসন হোম বাটন চাপলেও ব্যাকগ্রাউন্ডে বাজতে থাকে।
3. **AudioFocus মিসিং ও TTS/MediaPlayer ক্র্যাশ-ঝুঁকি:**
   - Android `AudioFocus` ও `ACTION_AUDIO_BECOMING_NOISY` (হেডফোন খুললে পজ) হ্যান্ডলিং নেই; একাধিক অডিও ইঞ্জিন একসাথে বাজতে পারে।
   - [BanglaTTSManager.kt](app/src/main/java/com/gigabyte/bookstore/domain/tts/BanglaTTSManager.kt)-এ মেইন থ্রেডে `Thread.sleep(50)`, ইনফিনিট রি-ইনিট লুপ ও থ্রেড-আনসেফ `listeners` লিস্ট রয়েছে।
   - [RegionalAudioPlayer.kt](app/src/main/java/com/gigabyte/bookstore/learning/domain/audio/RegionalAudioPlayer.kt) ও [QuranRecitationPlayer.kt](app/src/main/java/com/gigabyte/bookstore/learning/domain/audio/QuranRecitationPlayer.kt)-এ `stop()` কল হলে coroutine ঝুলে থাকতে পারে বা `mp.start()`-এ `IllegalStateException` হতে পারে; `TtsStepEngine.shutdown()`-এ `regionalAudioPlayer.stop()` মিসিং।
4. **মেমোরি লিক, মেইন-থ্রেড ল্যাগ ও `!!` ক্র্যাশ ঝুঁকি:**
   - [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt)-এ `MerchantPaymentWebViewDialog` কখনো `WebView.destroy()` করে না।
   - [HashirGolpoViewModel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/story/HashirGolpoViewModel.kt) ও [MotivationalStoryViewModel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/story/MotivationalStoryViewModel.kt)-এর `onCleared()`-এ `ttsManager.removeListener(...)` কল করা হয় না।
   - `MultiLangAudioPlayer` ও `KanaAudioPlayer` `scope.cancel()` করে না; [TextReaderScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/reader/TextReaderScreen.kt) কম্পোজিশনের ভেতরে regex চাঙ্কিং করে এবং স্ক্রলের প্রতি পিক্সেলে SharedPreferences রাইট করে।
   - `LibraryScreen`, `LastReadScreen`, `AppOpenAdManager`, `LoginScreen`, `HomeScreen`, `PaymentScreen`, `PaymentApprovalScreen`-এ ফোর্সড `!!` ও `context as? Activity` কাস্ট, এবং [BookCoverView.kt](app/src/main/java/com/gigabyte/bookstore/presentation/components/BookCoverView.kt)-এ `Int.MIN_VALUE` মডিউলো ক্র্যাশ ঝুঁকি।

### সমাধান পরিকল্পনা
- [ ] সিঙ্গেলটন `app.preferences` ইনজেক্ট করা (`TtsStepEngine`, `MultiLangAudioPlayer`, `KanaAudioPlayer`)।
- [ ] `AudiobookForegroundService` `ACTION_STOP` রিসারেকশন ফিক্স, `MainActivity.onStop()`-এ `app.lessonAudio` নিরাপদে থামানো, এবং সেন্ট্রাল AudioFocus + Noisy Receiver যুক্ত করা।
- [ ] `BanglaTTSManager`-এ `Thread.sleep` সরিয়ে নন-ব্লকিং হ্যান্ডলার/কোরুটিন, `CopyOnWriteArrayList`, এবং রি-ইনিট লিমিট বসানো; `RegionalAudioPlayer` ও `QuranRecitationPlayer`-এ নিরাপদ রিজিউম/স্টপ নিশ্চিত করা।
- [ ] `WebView` `onRelease` ক্লিনআপ, ViewModel লিসেনার ও স্কোপ ক্লিনআপ, `TextReaderScreen`-এ `LaunchedEffect`/`remember` + `.debounce(500L)` স্ক্রল সেভ, `Context.findActivity()` এক্সটেনশন এবং সব `!!` ও `BookCoverView` সেফ-কাস্ট ফিক্স করা।

---

## Phase 5: সিকিউরিটি ও ব্যাকএন্ড হার্ডেনিং (Firebase Console + Cloud Functions সমন্বয় প্রয়োজন)

> [!CAUTION]
> এই ফেজের সমস্যাগুলো সরাসরি ডেটা নিরাপত্তা ও আর্থিক লেনদেনের সাথে জড়িত। এর মধ্যে কিছু কাজ Android ক্লায়েন্টে করা যাবে (**Phase 5A**), আর মূল ডাটাবেস/পেমেন্ট/অথেন্টিকেশন সিকিউরিটির জন্য **Firebase Auth, Firestore Rules ও Cloud Functions** ডিপ্লয় করতে হবে (**Phase 5B**)।

### চিহ্নিত সমস্যা
1. **সম্পূর্ণ ওপেন Firestore Rules:** [firestore.rules](../ReactFrontend/firestore.rules)-এ `allow read, write: if true` — যে কেউ ইন্টারনেট থেকে সব ইউজারের ডেটা, পিন, ব্যালেন্স, অ্যাডমিন স্ট্যাটাস ও পেমেন্ট সেটিংস পড়তে ও বদলাতে পারে।
2. **রিপোজিটরিতে Release Keystore ও পাসওয়ার্ড:** `android/my-upload-key.jks` এবং [build.gradle.kts](app/build.gradle.kts)-এ ফলব্যাক পাসওয়ার্ড `"bookstore123"` কমিট করা আছে।
3. **রিয়েল Auth অনুপস্থিত ও ফুল-কালেকশন স্ক্যান:** `firebase-auth` কমেন্ট-আউট করা; `findEmailByPhone()` পুরো `users` কালেকশন ডাউনলোড করে। অ্যাডমিন ইমেইল (`teamgigabyte10@gmail.com`) ক্লায়েন্টে হার্ডকোডেড।
4. **প্লেইনটেক্সট ওয়ালেট PIN ও অনিরাপদ রিসেট:** ৪-ডিজিট PIN প্লেইনটেক্সটে সেভ হয়; `.endsWith` ফোন চেক দিয়ে OTP ছাড়াই PIN রিসেট করা যায়; উইথড্রয়াল/সেলফ-পারচেজে PIN চাওয়া হয় না।
5. **ক্লায়েন্ট-সাইড মার্চেন্ট ইনস্ট্যান্ট আনলক ও নন-ট্রানজ্যাকশনাল ব্যালেন্স:** [PaymentScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/payment/PaymentScreen.kt)-এ যেকোনো URL-এ `status=success` বা `/success` থাকলেই সার্ভার ভেরিফিকেশন ছাড়া প্যাকেজ আনলক হয়; [UserRepository.kt](app/src/main/java/com/gigabyte/bookstore/data/repository/UserRepository.kt)-এ ব্যালেন্স আপডেট Firestore Transaction ছাড়া চলে (ডাবল-স্পেন্ড / ডাবল-ক্রেডিট ঝুঁকি)।
6. **প্যাকেজিং, ব্যাকআপ ও কনফিগ বাগ:**
   - [build.gradle.kts](app/build.gradle.kts)-এ `firebase-appcheck-debug` রিলিজ বিল্ডেও `implementation` দিয়ে যুক্ত।
   - [AndroidManifest.xml](app/src/main/AndroidManifest.xml)-এ `allowBackup="true"` (খালি `backup_rules.xml`), এবং `usesCleartextTraffic="false"` মিসিং।
   - [file_paths.xml](app/src/main/res/xml/file_paths.xml) পুরো `filesDir` (`path="."`) এক্সপোজ করে।
   - `updateAppPricingConfig` `SetOptions.merge()` ছাড়া `.set()` করায় ফোর্স-আপডেট ফিল্ড মুছে যায়; `savePricingConfig` `packagePrices` ও `updateFeatures` সেভ করে না।

### সমাধান পরিকল্পনা
- **Phase 5A (Android ক্লায়েন্টে এখনই করা যাবে):**
  - [ ] `firebase-appcheck-debug` → `debugImplementation`, `allowBackup="false"`, `usesCleartextTraffic="false"` + পেমেন্ট লিংকে শুধু `https://` অনুমোদন, `file_paths.xml` শুধু নির্দিষ্ট সাবফোল্ডারে সীমাবদ্ধ করা।
  - [ ] `updateAppPricingConfig`-এ `SetOptions.merge()` এবং `savePricingConfig`-এ `packagePrices` ও `updateFeatures` পার্সিস্ট করা।
  - [ ] ওয়ালেট ব্যালেন্স অপারেশনগুলো Firestore `runTransaction` দিয়ে অ্যাটমিক করা, মার্চেন্ট ওয়েবভিউতে পেমেন্ট গেটওয়ে হোস্ট-ভ্যালিডেশন যোগ করা, এবং PIN হ্যাশিং (SHA-256 + salt) ও উইথড্রয়াল/পারচেজে PIN বাধ্যতামূলক করা।
  - [ ] [build.gradle.kts](app/build.gradle.kts) থেকে হার্ডকোডেড ফলব্যাক পাসওয়ার্ড সরানো (এবং Play Console-এ Upload Key রোটেশন গাইড)।
- **Phase 5B (সার্ভার / Firebase Console-এ করণীয়):**
  - [ ] Firebase Auth সক্রিয় করা + Admin Custom Claims, কঠোর [firestore.rules](../ReactFrontend/firestore.rules) ডিপ্লয়, এবং মার্চেন্ট পেমেন্ট ওয়েবহুক ভেরিফিকেশন + ফোন লুকআপ + OTP PIN রিসেটের জন্য Cloud Functions তৈরি করা।

---

## Phase 6: ডেড কোড ও রিপোজিটরি ক্লিনআপ

### চিহ্নিত সমস্যা
- অব্যবহৃত [ReferralScreen.kt](app/src/main/java/com/gigabyte/bookstore/presentation/referral/ReferralScreen.kt) (১,১৭৩ লাইন ডুপ্লিকেট), ৫টি অব্যবহৃত হোম কম্পোনেন্ট ([BundleCard.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/components/BundleCard.kt), [BundleDetailsBottomSheet.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/components/BundleDetailsBottomSheet.kt), [CourseCard.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/components/CourseCard.kt), [HeroBannerCarousel.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/components/HeroBannerCarousel.kt), [SectionHeader.kt](app/src/main/java/com/gigabyte/bookstore/presentation/home/components/SectionHeader.kt)), `HomeScreen.kt`-এর ডেড ফাংশন, `src/main/java/.../lesson/.recall/` স্ট্রে ফাইল, এবং অব্যবহৃত `READ_SMS` ফ্লো ([SmsVerificationHelper.kt](app/src/main/java/com/gigabyte/bookstore/data/util/SmsVerificationHelper.kt))।

### সমাধান পরিকল্পনা
- [ ] সব রেফারেন্স যাচাই করে ডেড ফাইল ও অব্যবহৃত কোড নিরাপদে রিমুভ করা যাতে বিল্ড সাইজ ও মেইনটেন্যান্স ঝামেলা কমে।

---

## প্রস্তাবিত বাস্তবায়ন ক্রম

1. **প্রথম ধাপে (Android ক্লায়েন্ট ফিক্স):** **Phase 1 → Phase 2 → Phase 3 → Phase 4 → Phase 5A → Phase 6** (প্রতিটি ফেজ আলাদা পরিষ্কার কমিটে)।
2. **দ্বিতীয় ধাপে (ব্যাকএন্ড ও Firebase):** Firebase প্রোজেক্ট/Cloud Functions রেডি থাকলে **Phase 5B** (Auth + কঠোর Firestore Rules + পেমেন্ট ভেরিফিকেশন ফাংশন)।
