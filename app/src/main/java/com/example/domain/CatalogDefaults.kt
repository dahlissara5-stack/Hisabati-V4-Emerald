package com.example.domain

data class CatalogProduct(
    val name: String,
    val emoji: String,
    val categoryKey: String,
    val categoryLabel: String,
    val defaultUnit: String = "كغ",
    val imageUri: String = "",
    val priceCents: Long = 0L
)

data class QuickExpensePreset(
    val id: Long,
    val icon: String,
    val name: String,
    val amountCents: Long,
    val category: String
)

data class BudgetEnvelopeItem(
    val id: Long,
    val name: String,
    val amountCents: Long,
    val expenseCategory: String = ""
)

object CatalogDefaults {
    val categoryTabs: List<Pair<String, String>> = listOf(
        "veg" to "خضر",
        "fruit" to "فواكه",
        "wmeat" to "لحوم بيضاء",
        "rmeat" to "لحوم حمراء",
        "fish" to "أسماك",
        "spices" to "توابل",
        "grains" to "حبوب وبقوليات",
        "flour" to "فرينة وسميد",
        "food" to "مواد غذائية",
        "gasdrinks" to "مشروبات غازية",
        "stilldrinks" to "مشروبات غير غازية",
        "cleaning" to "مواد النظافة",
        "menwear" to "ملابس رجالية",
        "womenwear" to "ملابس نسائية",
        "kidswear" to "ملابس أطفال"
    )

    val products: List<CatalogProduct> = listOf(
        // خضر
        CatalogProduct("بطاطا", "🥔", "veg", "خضر", "كغ", "https://fls-a15f1674-59e5-4511-b241-014900a4c8b4.laravel.cloud/products/5540e53e-c224-425c-825f-282ff475e539.webp"),
        CatalogProduct("طماطم", "🍅", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_tomato"),
        CatalogProduct("بصل", "🧅", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_onion"),
        CatalogProduct("ثوم", "🧄", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_garlic"),
        CatalogProduct("جزر", "🥕", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_carrot"),
        CatalogProduct("قرعة (كوسة)", "🥒", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_zucchini"),
        CatalogProduct("فلفل حلو", "🫑", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_green_pepper"),
        CatalogProduct("فلفل حار", "🌶️", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_chili"),
        CatalogProduct("باذنجان", "🍆", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_eggplant"),
        CatalogProduct("خيار", "🥒", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_cucumber"),
        CatalogProduct("خس (سلاطة)", "🥬", "veg", "خضر", "حبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_lettuce"),
        CatalogProduct("شفلور / بروكلي", "🥦", "veg", "خضر", "حبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_cauliflower"),
        CatalogProduct("ملفوف (كرنب)", "🥬", "veg", "خضر", "حبة", "https://samvirke.dk/sites/default/files/styles/image_component_large/public/2017-01/kal1.jpg.jpeg?itok=Zrm8XOEe"),
        CatalogProduct("جلبانة", "🫛", "veg", "خضر", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_peas"),
        CatalogProduct("معدنوس وقزبر", "🌿", "veg", "خضر", "حبة", "https://gomagcdn.ro/domains2/aromaworld.ro/files/product/original/ulei-esential-patrunjel-seminte-parsley-seed-15ml-226-851211.jpg"),
        // فواكه
        CatalogProduct("تفاح", "🍎", "fruit", "فواكه", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_apple"),
        CatalogProduct("موز", "🍌", "fruit", "فواكه", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_banana"),
        CatalogProduct("برتقال", "🍊", "fruit", "فواكه", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_orange"),
        CatalogProduct("فراولة", "🍓", "fruit", "فواكه", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_strawberry"),
        CatalogProduct("رمان", "🍎", "fruit", "فواكه", "كغ", "https://cdn.pixabay.com/photo/2018/11/24/18/09/pomegranate-3835997_1280.jpg"),
        CatalogProduct("ليمون (قارص)", "🍋", "fruit", "فواكه", "كغ", "https://cdn.pixabay.com/photo/2021/12/31/03/01/lemon-6904888_1280.jpg"),
        CatalogProduct("تمر", "🌴", "fruit", "فواكه", "كغ", "https://cdn.pixabay.com/photo/2021/09/19/19/18/dates-6638825_1280.jpg"),
        CatalogProduct("عنب", "🍇", "fruit", "فواكه", "كغ", "https://cdn.pixabay.com/photo/2019/03/30/06/36/grapes-4090683_1280.png"),
        CatalogProduct("دلاع (بطيخ)", "🍉", "fruit", "فواكه", "حبة", "https://ecommerce-platform-api.brandnista.co.th/uploads/images/image-1777240862422.png"),
        // لحوم بيضاء
        CatalogProduct("دجاج كامل", "🍗", "wmeat", "لحوم بيضاء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Chicken%20meat.jpg?width=480"),
        CatalogProduct("صدر دجاج", "🍗", "wmeat", "لحوم بيضاء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/CHICKEN%20BREAST.jpg?width=480"),
        CatalogProduct("أفخاذ دجاج", "🍗", "wmeat", "لحوم بيضاء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Raw%20broiler%20chicken.jpg?width=480"),
        CatalogProduct("كبد دجاج", "🥩", "wmeat", "لحوم بيضاء", "كغ", "https://cdn.pixabay.com/photo/2024/07/12/08/16/liver-8889885_1280.jpg"),
        CatalogProduct("ديك رومي (داند)", "🦃", "wmeat", "لحوم بيضاء", "كغ", "https://cdn.pixabay.com/photo/2014/04/05/11/19/turkey-315079_1280.jpg"),
        // لحوم حمراء
        CatalogProduct("لحم بقري", "🥩", "rmeat", "لحوم حمراء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Raw%20beef.jpg?width=480"),
        CatalogProduct("لحم هبرة", "🥩", "rmeat", "لحوم حمراء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Beef%20meat.jpg?width=480"),
        CatalogProduct("لحم غنمي", "🍖", "rmeat", "لحوم حمراء", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Lamb%20meat.jpg?width=480"),
        CatalogProduct("مرقاز / نقانق", "🌭", "rmeat", "لحوم حمراء", "كغ", "https://cdn.pixabay.com/photo/2022/01/07/20/44/sausage-6922637_1280.jpg"),
        // أسماك
        CatalogProduct("سردين", "🐟", "fish", "أسماك", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_sardines"),
        CatalogProduct("سمك دوراد/أبيض", "🐟", "fish", "أسماك", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Sea%20Bream.jpg?width=480"),
        CatalogProduct("جمبري (كروفيت)", "🦐", "fish", "أسماك", "كغ", "https://commons.wikimedia.org/wiki/Special:FilePath/Fresh%20shrimps.jpg?width=480"),
        // توابل
        CatalogProduct("فلفل أسود", "⚫", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2020/08/19/15/32/pepper-5501218_1280.jpg"),
        CatalogProduct("كمون", "🌿", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2020/07/06/14/14/cumin-5377180_640.jpg"),
        CatalogProduct("راس الحانوت", "🌶️", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2017/02/28/11/53/spices-2105541_1280.jpg"),
        CatalogProduct("كركم", "🟡", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2018/09/09/22/06/turmeric-3665655_1280.jpg"),
        CatalogProduct("فلفل عكري (بابريكا)", "🌶️", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2023/12/17/12/21/food-dye-8454122_1280.jpg"),
        CatalogProduct("زنجبيل", "🫚", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2018/02/26/23/20/fresh-3184274_1280.jpg"),
        CatalogProduct("قرفة", "🪵", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2023/06/15/18/08/cinnamon-8066250_1280.jpg"),
        CatalogProduct("زعفران", "🧡", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2017/10/09/22/37/saffron-2835241_1280.jpg"),
        CatalogProduct("قصبر (كزبرة يابسة)", "🌿", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2013/07/25/12/03/coriander-166990_1280.jpg"),
        CatalogProduct("كروية", "🌱", "spices", "توابل وبهارات", "غ", "https://cdn.pixabay.com/photo/2015/11/18/17/14/whole-cumin-1049551_1280.jpg"),
        CatalogProduct("زعتر ورند", "🍃", "spices", "توابل وبهارات", "حزمة", "https://cdn.pixabay.com/photo/2013/06/01/03/07/thyme-115348_1280.jpg"),
        CatalogProduct("ثوم وبصل بودرة", "🧄", "spices", "توابل وبهارات", "علبة", "https://cdn.pixabay.com/photo/2016/05/22/12/19/still-life-1408377_1280.jpg"),
        CatalogProduct("ملح", "🧂", "spices", "توابل وبهارات", "كغ", "https://cdn.pixabay.com/photo/2015/10/22/11/31/salt-1001054_1280.jpg"),
        // مواد غذائية
        CatalogProduct("خبز", "🥖", "food", "مواد غذائية", "حبة", "https://commons.wikimedia.org/wiki/Special:FilePath/Photograph%20of%20Bread.jpg?width=480"),
        CatalogProduct("حليب", "🥛", "food", "مواد غذائية", "لتر", "https://commons.wikimedia.org/wiki/Special:FilePath/Milk%20001.JPG?width=480"),
        CatalogProduct("بيض", "🥚", "food", "مواد غذائية", "حبة", "https://commons.wikimedia.org/wiki/Special:FilePath/Chicken%20Eggs.jpg?width=480"),
        CatalogProduct("سميد", "🌾", "flour", "فرينة وسميد", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_semolina"),
        CatalogProduct("فرينة", "🥖", "flour", "فرينة وسميد", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_flour"),
        CatalogProduct("زيت المائدة", "🌻", "food", "مواد غذائية", "لتر", "https://cdn.pixabay.com/photo/2017/09/17/20/48/oil-2759779_1280.jpg"),
        CatalogProduct("زيت زيتون", "🫒", "food", "مواد غذائية", "لتر", "https://cdn.pixabay.com/photo/2016/11/29/04/06/olive-oil-1867229_1280.jpg"),
        CatalogProduct("سكر", "🍬", "food", "مواد غذائية", "كغ", "https://cdn.pixabay.com/photo/2014/10/11/21/34/sugar-485046_1280.jpg"),
        CatalogProduct("قهوة", "☕", "food", "مواد غذائية", "علبة", "https://commons.wikimedia.org/wiki/Special:FilePath/Coffee%20beans.jpg?width=480"),
        CatalogProduct("جبن (فرماج)", "🧀", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2016/03/05/19/24/block-1238392_1280.jpg"),
        CatalogProduct("زبدة", "🧈", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2020/02/23/08/42/butter-4872620_1280.jpg"),
        CatalogProduct("كسكس", "🍲", "flour", "فرينة وسميد", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_couscous"),
        CatalogProduct("أرز", "🍚", "grains", "حبوب وبقوليات", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_rice"),
        CatalogProduct("سباغيتي / مقرونة", "🍝", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_spaghetti"),
        CatalogProduct("عدس", "🫘", "grains", "حبوب وبقوليات", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_lentils"),
        CatalogProduct("لوبيا يابسة", "🫘", "grains", "حبوب وبقوليات", "كغ", "https://cdn.pixabay.com/photo/2015/10/22/11/06/beans-1001032_1280.jpg"),
        CatalogProduct("طماطم مصبرة", "🥫", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_tomato_paste"),
        CatalogProduct("شعيرية", "🍜", "flour", "فرينة وسميد", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_vermicelli"),
        CatalogProduct("لسان الطير", "🍝", "flour", "فرينة وسميد", "كغ", "https://cdn.pixabay.com/photo/2018/07/24/20/18/pasta-3559956_1280.jpg"),
        CatalogProduct("حمص يابس", "🫘", "grains", "حبوب وبقوليات", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_chickpeas"),
        CatalogProduct("فاصولياء بيضاء", "🫘", "grains", "حبوب وبقوليات", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_white_beans"),
        CatalogProduct("تونة معلبة", "🐟", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_tuna"),
        CatalogProduct("سردين معلب", "🐟", "food", "مواد غذائية", "علبة"),
        CatalogProduct("هريسة", "🌶️", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_harissa"),
        CatalogProduct("زيتون", "🫒", "grains", "حبوب وبقوليات", "كغ", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_olives"),
        CatalogProduct("مايونيز", "🥫", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_mayonnaise"),
        CatalogProduct("حليب مجفف", "🥛", "food", "مواد غذائية", "علبة", "android.resource://com.aistudio.sandooqi.dzappk.emerald/drawable/img_prod_milk_powder"),
        CatalogProduct("شوفان", "🌾", "flour", "فرينة وسميد", "كغ", "https://cdn.pixabay.com/photo/2019/03/14/11/30/oats-4054667_1280.jpg"),
        CatalogProduct("شعير", "🌾", "flour", "فرينة وسميد", "كغ", "https://cdn.pixabay.com/photo/2017/10/26/16/33/barley-2891625_1280.jpg"),
        CatalogProduct("برغل", "🌾", "flour", "فرينة وسميد", "كغ", "https://cdn.pixabay.com/photo/2017/07/19/15/17/bulgur-2519399_1280.jpg"),
        CatalogProduct("خل", "🍾", "food", "مواد غذائية", "لتر", "https://cdn.pixabay.com/photo/2018/06/29/20/54/apple-cider-vinegar-3506650_1280.jpg"),
        CatalogProduct("عسل", "🍯", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2015/06/27/16/35/honey-823614_1280.jpg"),
        CatalogProduct("مربى", "🍓", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2017/06/30/16/26/strawberries-2458697_1280.jpg"),
        CatalogProduct("شاي", "🍵", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2019/03/23/21/57/tea-4076451_1280.jpg"),
        CatalogProduct("كاكاو", "🍫", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2020/11/23/10/39/cocoa-5769324_1280.jpg"),
        CatalogProduct("خميرة الخبز", "🧫", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2022/01/18/08/43/yeast-6946617_1280.jpg"),
        CatalogProduct("خميرة كيميائية", "🥄", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2021/03/07/08/53/powder-6075570_1280.jpg"),
        CatalogProduct("زبدة الفول السوداني", "🥜", "food", "مواد غذائية", "علبة", "https://cdn.pixabay.com/photo/2020/03/17/14/20/peanut-butter-4940489_1280.jpg"),
        // مشروبات غازية متداولة في الجزائر — صور حقيقية لعبوات المنتجات
        CatalogProduct("سيليكتو قارورة زجاجية 1 لتر", "🥤", "gasdrinks", "مشروبات غازية", "حبة",
            "https://hamoud-boualem.com/app/uploads/2024/03/1L-verre-1-scaled.jpg"),
        CatalogProduct("حمود البيضاء قارورة 1 لتر", "🥤", "gasdrinks", "مشروبات غازية", "حبة",
            "https://hamoud-boualem.com/app/uploads/2024/03/Blanche-1L-pet-min.png"),
        CatalogProduct("Slim برتقال 25 سل", "🥤", "gasdrinks", "مشروبات غازية", "حبة",
            "https://hamoud-boualem.com/app/uploads/2024/03/25CL-verre-2-scaled.jpg"),
        CatalogProduct("حمود كولا 1 لتر", "🥤", "gasdrinks", "مشروبات غازية", "حبة",
            "https://hamoud-boualem.com/app/uploads/2024/06/cola-bouteillle-1l.png"),
        CatalogProduct("نڨاوس Classic Orange غازي 2 لتر", "🥤", "gasdrinks", "مشروبات غازية", "حبة",
            "https://moroccansouq.ca/cdn/shop/files/ngaous-classic-orange-soda-2l-algerian-soft-drink-zaytunamartca-5689903_2048x.png?v=1779707232"),
        // مشروبات غير غازية متداولة في الجزائر — صور حقيقية للعبوات
        CatalogProduct("عصير رويبة برتقال 1 لتر", "🧃", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://www.nahla.shop/public/images/restaurant/items/item375910290.jpg"),
        CatalogProduct("عصير نڨاوس برتقال 2 لتر", "🧃", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://topribejaia.com/wp-content/uploads/2021/07/Ngaous-Jus-2l.jpg"),
        CatalogProduct("عصير Ramy برتقال 1 لتر", "🧃", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://www.butigon.com/958-large_default/zumo-ramy-de-naranja-1l.jpg"),
        CatalogProduct("Candia Twist خوخ ومشمش 20 سل", "🧃", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://cordoba381175425.wordpress.com/wp-content/uploads/2021/01/produits-candia-algerie-twist-paeche-abricot-1.png"),
        CatalogProduct("ماء إيفري 1.5 لتر", "💧", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://topribejaia.com/wp-content/uploads/2021/07/Ifri-Eau-Minerales-1.5L.jpg"),
        CatalogProduct("ماء طودجة 1.5 لتر", "💧", "stilldrinks", "مشروبات غير غازية", "حبة",
            "https://i0.wp.com/www.taibaoline.com/wp-content/uploads/2024/03/Remove-bg.ai_1711223508981.png?fit=600%2C600&ssl=1"),
        // مواد النظافة: صور فوتوغرافية مستقلة لكل منتج
        CatalogProduct("سائل غسل الأواني", "🧴", "cleaning", "مواد النظافة", "لتر",
            "https://www.trolley.co.uk/img/product/UDH695"),
        // مساحيق الغسيل المتداولة في الجزائر: أسماء وأحجام واستعمالات منفصلة
        CatalogProduct("مسحوق ISIS متعدد الاستعمالات 300غ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://www.assly.dz/wp-content/uploads/2018/08/808-Lessive-isis-340g-sac-c24pcs.jpg"),
        CatalogProduct("مسحوق ISIS متعدد الاستعمالات 750غ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق ISIS متعدد الاستعمالات 1.5كغ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق ISIS للغسالة 2.5كغ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق OMO للغسيل اليدوي 300غ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://www.lemarcheci.com/upload/1Q48102020_24600_Oct648777qeni.jpg"),
        CatalogProduct("مسحوق OMO للغسيل اليدوي 800غ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق OMO للغسالة 2.5كغ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق LE CHAT للغسيل اليدوي 300غ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://topribejaia.com/wp-content/uploads/2021/08/Le-Chat-Lessive-Linge-Machine-Main-En-Poudre-Proprete-En-Profondeur-800g-.jpg"),
        CatalogProduct("مسحوق LE CHAT للغسيل اليدوي 750غ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق LE CHAT للغسالة 2.5كغ", "🧺", "cleaning", "مواد النظافة", "كيس"),
        CatalogProduct("مسحوق BINGO للغسيل اليدوي 750غ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://delivery.yassir.com/_next/image?q=75&url=https%3A%2F%2Fstorage.googleapis.com%2Flmd-marketplace-uploads-prd%2Fimages%2F303d12a2-6c41-4d4f-a3f0-94cce01dc8ea.png&w=3840"),
        CatalogProduct("مسحوق BINGO للغسالة 2.5كغ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://www.elkhabar.com/storage/images/article/d_0eaba5938e45638313b39e7955f5b871.webp"),
        CatalogProduct("مسحوق ARIEL للغسالة 5كغ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://i5.walmartimages.com/asr/0f0a8ac7-5dd9-41d0-8f36-dba71b755554.740efd7e1f5ecca041cfeb101dd69c58.jpeg"),
        CatalogProduct("مسحوق SURF ليمون 800غ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://ouiket.com/cdn/shop/files/surffresh_1200x.jpg?v=1709286267"),
        CatalogProduct("مسحوق AIGLE MATIC للغسالة 3كغ", "🧺", "cleaning", "مواد النظافة", "كيس",
            "https://salpacemballage.com/upload/course_12.jpeg"),
        CatalogProduct("ماء جافيل", "🧴", "cleaning", "مواد النظافة", "لتر",
            "https://emf-catalogue.co.uk/api/image/file/13871"),
        CatalogProduct("منظف الأرضيات", "🧹", "cleaning", "مواد النظافة", "لتر",
            "https://cdn11.bigcommerce.com/s-axqppvczl4/images/stencil/1280x1280/products/2119/15070/apishkzbk__43361.1644519128.jpg?c=2"),
        CatalogProduct("منظف المرحاض", "🚽", "cleaning", "مواد النظافة", "لتر",
            "https://media.naheed.pk/catalog/product/cache/2f2d0cb0c5f92580479e8350be94f387/1/1/1125161-new-1.jpg"),
        CatalogProduct("منظف الزجاج", "🪟", "cleaning", "مواد النظافة", "قارورة",
            "https://production-endpoint.azureedge.net/images/6GSJCD1NBSQJ0C3O6KO30/7a53eaef-d987-4d3e-8c33-5c1b91b3c8a5/49647_500x500_500x500.tif.jpg"),
        CatalogProduct("قفازات التنظيف", "🧤", "cleaning", "مواد النظافة", "زوج",
            "https://sonee.com.mv/cdn/shop/files/549897.jpg?v=1739249272"),
        // ملابس رجالية — صور فوتوغرافية حقيقية مستقلة
        CatalogProduct("قميص وبنطال رجالي", "👔", "menwear", "ملابس رجالية", "طقم",
            "https://marcnolan.com/cdn/shop/articles/57328235_1201954809972014_3192740579912280817_n_b053181c-a56d-4916-ba32-4d7a64f11399.jpg?v=1596540035&width=2048"),
        CatalogProduct("قميص وبنطال وحذاء رجالي", "👞", "menwear", "ملابس رجالية", "طقم",
            "https://karaku.co.kr/cdn/shop/files/KRK-GPD-GS1344-05.jpg?v=1761717533&width=1200"),
        // ملابس نسائية — صور فوتوغرافية حقيقية مستقلة
        CatalogProduct("قميص نسائي وتنورة جينز", "👚", "womenwear", "ملابس نسائية", "طقم",
            "https://dandara.es/img/cms/blouses.jpg"),
        CatalogProduct("بلوزة وتنورة نسائية", "👗", "womenwear", "ملابس نسائية", "طقم",
            "https://www.limberry.de/cdn-cgi/image/width%3D3000%2Cquality%3D85%2Cformat%3Dauto/media/b3/e7/db/1650457024/Gottseidank-FS22-Bluse-Laisa-3303-Reinweiss-outfit-2.jpg"),
        // ملابس الأطفال — صور فوتوغرافية حقيقية مستقلة
        CatalogProduct("طقم بناتي جاكيت جينز ولباس أصفر", "👧", "kidswear", "ملابس أطفال", "طقم",
            "https://cdn.shopify.com/s/files/1/0646/0211/2255/files/O1CN01GajjKW1bfqQaLQo2b__2217884603493-0-cib.jpg?v=1743068837"),
        CatalogProduct("طقم أولادي جاكيت وبنطال جينز", "🧒", "kidswear", "ملابس أطفال", "طقم",
            "https://juniorkids.ca/cdn/shop/products/WhatsAppImage2023-02-28at12.15.12.jpg?v=1753126853")
    )

    val units = listOf("حبة", "كغ", "غ", "لتر", "مل", "علبة", "حزمة")

    val expenseCategories = listOf(
        "مواد غذائية", "مواد النظافة", "خضر وفواكه", "لحوم وأسماك", "توابل وبهارات", "نقل ومواصلات",
        "فواتير", "صحة ودواء", "ملابس", "تعليم", "صيانة", "أخرى"
    )

    val defaultDebtActivities = listOf(
        "مواد غذائية",
        "دواء",
        "كنكايري",
        "أدوات مدرسية",
        "دخان وتبغ",
        "خضر",
        "لحوم",
        "دجاج",
        "فواتير",
        "ملابس",
        "نقل ومواصلات",
        "صيانة",
        "أخرى"
    )

    val standardBills = listOf(
        "فاتورة الغاز والكهرباء",
        "فاتورة الإنترنت",
        "فاتورة الكراء",
        "فاتورة الماء"
    )

    val rentUnits = listOf(
        "كراء سكن",
        "كراء محل",
        "كراء كراج",
        "كراء محل رقم 01",
        "كراء محل رقم 02"
    )

    val sewingStages = listOf(
        "جديدة", "قيد القص", "قيد الخياطة", "بانتظار التجربة", "جاهزة", "تم التسليم"
    )

    val defaultQuickExpenses = listOf(
        QuickExpensePreset(1L, "🥖", "خبز", 40_00L, "مواد غذائية"),
        QuickExpensePreset(2L, "🥛", "حليب", 120_00L, "مواد غذائية"),
        QuickExpensePreset(3L, "☕", "قهوة", 100_00L, "مواد غذائية"),
        QuickExpensePreset(4L, "🚕", "نقل", 200_00L, "نقل ومواصلات"),
        QuickExpensePreset(5L, "🥦", "خضر سريعة", 300_00L, "خضر وفواكه")
    )

    val defaultBudgetEnvelopes = listOf(
        BudgetEnvelopeItem(1L, "الكراء", 0L),
        BudgetEnvelopeItem(2L, "المصروف", 0L)
    )

    val seasonalOccasions = listOf(
        "رمضان" to "🌙",
        "عيد الفطر" to "🎁",
        "عيد الأضحى" to "🐑",
        "الدخول المدرسي" to "🎒",
        "أعراس ومناسبات" to "💐",
        "عطلة صيفية" to "☀️"
    )
}
