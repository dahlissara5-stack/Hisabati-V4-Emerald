# تقرير فحص واستعادة Royal3 من APK

**الحالة:** فحص مرجعي — لا تُعد هذه الوثيقة استعادة للمصدر الأصلي.

## 1. هوية الملف المفحوص

- الاسم: `Hisabati-Royal-2.73-R3.apk`
- SHA-256: `8df068c7f4484792f3a883e1dca7c27e89374a9cd80c8523532cb2eb011e47e3`
- حجم الملف: نحو 32 MB
- Package ID: `com.aistudio.sandooqi.dzappk.emerald.test`
- اسم الإصدار في Manifest: `2.73-Royal3`
- versionCode: `16`
- اسم التطبيق في Manifest: `حساباتي تجريبي`
- يحتوي الأرشيف على 12 ملف DEX و616 مدخلاً إجمالاً، منها 476 مدخلاً ضمن `res/`.

**تنبيه مهم:** هذه نسخة تجريبية منفصلة عن التطبيق الرسمي. لا تُثبّت فوق النسخة الرسمية ولا تُعامل على أنها APK تحديث رسمي.

## 2. ما أمكن التحقق منه داخل APK

### مكوّنات Royal التي ظهرت أسماؤها في DEX

- `RoyalBottomDockKt`
- `RoyalIconKt`
- `LiquidGlassPanelKt`
- `RoyalGlassKt`
- `RoyalDashboardKt`
- `RoyalProgressKt`
- `RoyalTreasuryKt`
- `DashboardSnapshotKt`
- `DebtManagementCenterKt`
- `DockVisibilityKt`
- `FullRedesignHomeScreenKt`

ظهور الاسم يثبت وجود صنف/ملف مترجم بهذا الاسم في APK، لكنه لا يعيد نص Kotlin الأصلي ولا يثبت وحده اعتماد الشاشة في كل مسارات التطبيق.

### موارد الصور

تم التحقق من وجود 16 صورة PNG أصلية، أبعاد كل واحدة 256×256، ضمن مجموعات أزرق/ذهبي لهذه الرموز:

- الديون: `royal_debt_blue`, `royal_debt_gold`
- المصروفات: `royal_expenses_blue`, `royal_expenses_gold`
- الشعار: `royal_logo_blue`, `royal_logo_gold`
- التقارير: `royal_reports_blue`, `royal_reports_gold`
- الادخار: `royal_savings_blue`, `royal_savings_gold`
- الخياطة: `royal_sewing_blue`, `royal_sewing_gold`
- الأدوات: `royal_tools_blue`, `royal_tools_gold`
- المحفظة: `royal_wallet_blue`, `royal_wallet_gold`

يوجد أيضاً مورد باسم `royal_mono`، لكن النسخة داخل APK هي Android Binary XML وليست ملف VectorDrawable نصياً جاهزاً للنسخ إلى مجلد المصادر؛ يجب إعادة بنائه والتحقق منه قبل اعتماده.

## 3. المقارنة مع الفرع الرسمي main

تم فحص الشجرة عند commit:

`769f02f1d84b61f75b08a4c7dccb3ffd8c2e5799`

المستودع الرسمي يحتوي بالفعل على ملفات الواجهة المشتركة التي نُقلت سابقاً، ومنها:

- `MainActivity.kt`
- `HeaderAndNav.kt`
- `CommonComponents.kt`
- `FintechScreenHeader.kt`
- شاشات المنزل والميزانية والديون والمصروفات والتقارير والخزينة والخياطة والأدوات
- ملفات الألوان والثيم والخطوط

وهذا يتوافق مع نقل التصميم المشترك الذي دُمج في PR #175. لكنه لا يعني أن كل واجهات Royal3 الموجودة في APK أصبحت موجودة في `main`.

في فرع `integration/emerald-consolidated` ظهرت ملفات مصدر لبعض الأسماء المقابلة، ومنها `LiquidGlassPanel.kt` و`DebtManagementCenter.kt` و`FullRedesignHomeScreen.kt`. نُقل `LiquidGlassPanel.kt` إلى فرع الاستعادة الحالي كمكوّن واجهة مستقل قابل لإعادة الاستخدام. كما نُقلت `FullRedesignHomeScreen.kt` وحاسبة `BalanceSummaryCalculator` واختباراتها، وأصبح تبويب الرئيسية في `MainActivity` يستعمل شاشة Royal3 الجديدة مع إبقاء `HomeScreen.kt` القديمة دون حذف. لم تُنقل بقية شاشات Royal دفعة واحدة. أما الملفات الأخرى فما زالت مرجعاً للمراجعة، وليست سبباً لدمج فرع integration كاملاً.

## 4. اختلاف الحزمة والإصدار

| العنصر | APK Royal3 التجريبي | التطبيق الرسمي في main |
|---|---|---|
| Package ID | `com.aistudio.sandooqi.dzappk.emerald.test` | `com.aistudio.sandooqi.dzappk.emerald` |
| الإصدار | `2.73-Royal3` | `2.74` |
| versionCode | `16` | `84` |

لذلك يجب نقل الشاشات والموارد إلى مصدر التطبيق الرسمي وإعادة بنائه بتوقيعه وإعداداته الرسمية؛ لا يجوز تبديل اسم الحزمة في APK الجاهز أو اعتباره تحديثاً مباشراً.

## 5. خطة النقل الآمنة

1. إبقاء `main` كما هو وعدم استبداله بملفات مفككة من DEX.
2. إعادة بناء موارد Royal القابلة للاستخدام في مجلدات Android resources، ثم ربطها بالمكوّنات الموجودة.
3. مراجعة كل مكوّن Royal إضافي على حدة ومقارنته بمصادر `integration/emerald-consolidated`، إن وُجد مصدر واضح له.
4. عدم نقل منطق الشاشات التي تعتمد على كيانات أو حسابات أو migrations غير مراجعة.
5. تشغيل فحوص Kotlin وAndroid وبناء APK رسمي قبل أي دمج.

## 6. حدود الاستعادة

APK هو حزمة تشغيل مترجمة. يمكن استخراج الموارد وبعض الأسماء والنصوص والبنية المترجمة، لكن لا يمكن ضمان استعادة ملفات Kotlin/Gradle الأصلية أو تعليقات المطور أو تاريخ المشروع أو كل تفاصيل البناء. أي كود يعاد بناؤه من DEX يجب التعامل معه كإعادة تنفيذ، لا كاسترجاع مطابق للمصدر الأصلي.

**نطاق التغيير الحالي:** واجهة الشاشة الرئيسية ومكوّن زجاجي مستقل وحاسبة ملخص أرصدة مع اختبارات. لا توجد تغييرات في قاعدة البيانات أو عمليات تسجيل/دفع الأموال أو النسخ الاحتياطي أو ملفات التوقيع. يجب نجاح CI قبل اعتماد التغيير.
