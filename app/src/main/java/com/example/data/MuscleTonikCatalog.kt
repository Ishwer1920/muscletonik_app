package com.example.data

import com.example.R

object MuscleTonikCatalog {

    val defaultAnnouncements: List<String> = listOf(
        "YOUR FITNESS JOURNEY STARTS HERE",
        "EXCLUSIVE FITNESS DEALS",
        "AUTHENTIC SUPPLEMENTS. REAL VALUE."
    )

    val popularSearches: List<String> = listOf(
        "Creatine",
        "Whey Protein",
        "Whey Isolate",
        "Mass Gainer",
        "Pre-Workout",
        "G4E Nutrition",
        "MuscleBlaze",
        "Peanut Butter",
        "Shakers"
    )

    val featuredBrands: List<String> = listOf(
        "G4E Nutrition",
        "MuscleBlaze",
        "GNC",
        "Optimum Nutrition",
        "Dymatize",
        "MuscleTech",
        "Avvatar",
        "Isopure"
    )

    val heroBanners: List<HeroBannerOffer> = listOf(
        HeroBannerOffer(
            id = "banner_creatine_599",
            eyebrow = "FLASH NUTRITION DROP",
            headline = "CREATINE\nSTARTS AT ₹599",
            priceHighlight = "₹599",
            subtitle = "Pure micronised monohydrate • Verified authentic importer seals.",
            ctaLabel = "Shop Creatine",
            badgeText = "LIMITED OFFER",
            linkedProductId = "mb_creamp_599",
            linkedCategory = SupplementCategory.CREATINE,
            imageResId = R.drawable.img_prod_creatine_1796144123371
        ),
        HeroBannerOffer(
            id = "banner_build_strength",
            eyebrow = "LAUNCHING OFFER COMBO",
            headline = "BUILD YOUR\nSTRENGTH",
            priceHighlight = "₹2,499",
            subtitle = "GNC Pro Weight Gainer + Creatine + Shaker + Training T-Shirt.",
            ctaLabel = "Explore Combo",
            badgeText = "55% OFF",
            linkedProductId = "gnc_buy3_combo",
            linkedCategory = SupplementCategory.MASS_GAINER,
            imageResId = R.drawable.img_prod_preworkout_1796144122266
        ),
        HeroBannerOffer(
            id = "banner_premium_whey",
            eyebrow = "AUTHORIZED BRANDS",
            headline = "PREMIUM\nWHEY PROTEIN",
            priceHighlight = "₹4,499+",
            subtitle = "Optimum Nutrition, Dymatize & Avvatar whey protein & isolates.",
            ctaLabel = "Shop Whey",
            badgeText = "BESTSELLER",
            linkedProductId = "on_gold_whey",
            linkedCategory = SupplementCategory.WHEY_PROTEIN,
            imageResId = R.drawable.img_prod_whey_1796144121751
        ),
        HeroBannerOffer(
            id = "banner_next_goal",
            eyebrow = "MUSCLE TONIK PERFORMANCE",
            headline = "YOUR NEXT GOAL\nSTARTS HERE",
            priceHighlight = "7 GOALS",
            subtitle = "Curated stacks for Muscle Building, Fat Loss, Endurance & Recovery.",
            ctaLabel = "Browse Goals",
            badgeText = "NEW ARRIVAL",
            linkedProductId = "g4e_1mr_pre",
            linkedCategory = SupplementCategory.PRE_WORKOUT,
            imageResId = R.drawable.img_prod_preworkout_1796144122266
        ),
        HeroBannerOffer(
            id = "banner_launching_offers",
            eyebrow = "SPECIAL FITNESS OFFERS",
            headline = "EXCLUSIVE\nLAUNCHING OFFERS",
            priceHighlight = "UP TO 80%",
            subtitle = "Big savings on authentic supplements synced from muscletonik.com.",
            ctaLabel = "View Deals",
            badgeText = "80% OFF",
            linkedProductId = "g4e_creatine_80",
            linkedCategory = SupplementCategory.ALL,
            imageResId = R.drawable.img_prod_creatine_1796144123371
        )
    )

    val dailyStackSlots: List<DailyStackSlot> = listOf(
        DailyStackSlot(
            id = "slot_morning",
            timeLabel = "08:00 AM • Morning",
            title = "Daily Multivitamin & Fish Oil",
            dosage = "With breakfast as directed on label",
            linkedProductId = "gnc_omega_multi"
        ),
        DailyStackSlot(
            id = "slot_pre",
            timeLabel = "05:30 PM • Pre-Workout",
            title = "Pre-Workout & Electrolytes",
            dosage = "20 mins before training session",
            linkedProductId = "g4e_1mr_pre"
        ),
        DailyStackSlot(
            id = "slot_post",
            timeLabel = "07:15 PM • Post-Workout",
            title = "Whey Protein + Creatine",
            dosage = "Post-session recovery shake",
            linkedProductId = "on_gold_whey"
        )
    )

    /**
     * Bundled fallback catalog aligned with muscletonik.com.
     * Live pricing, inventory, nutritional tables, ingredients, and verified reviews
     * synchronize dynamically when GET /api/v1/products responds from the Hostinger VPS.
     */
    val products: List<Product> = listOf(
        Product(
            id = "g4e_creatine_80",
            name = "G4E 100% Creatine Monohydrate",
            brand = "G4E Nutrition",
            category = SupplementCategory.CREATINE,
            goals = listOf(TrainingGoal.STRENGTH_POWER, TrainingGoal.MUSCLE_BUILDING),
            priceInr = 499,
            mrpInr = 2499,
            weightLabel = "250 g",
            sizeOptions = listOf("250 g", "500 g"),
            flavorOptions = listOf("Unflavored", "Tangy Orange"),
            defaultFlavor = "Unflavored",
            servingsInfo = "Micronised Creatine Monohydrate",
            tags = listOf("Creatine", "Strength", "Launching Offer"),
            imageResId = R.drawable.img_prod_creatine_1796144123371,
            description = "G4E 100% Creatine Monohydrate listed in the Muscle Tonik Launching Offer collection for daily strength and power training support.",
            benefits = listOf(
                "Supports explosive training output and strength progression",
                "Unflavored micronised mixability for stacking with whey protein",
                "Supplied with Muscle Tonik authenticity seal verification"
            ),
            howToUse = "Follow the serving scoop and hydration directions printed on the product label.",
            batchPrefix = "MT-G4C-26",
            promoLabel = "LIMITED OFFER",
            isBestseller = true,
            isTrending = true,
            isLaunchingOffer = true,
            isNew = false
        ),
        Product(
            id = "gnc_buy3_combo",
            name = "Pro Weight Gainer Buy 3 Combo",
            brand = "GNC",
            category = SupplementCategory.MASS_GAINER,
            goals = listOf(TrainingGoal.WEIGHT_GAIN, TrainingGoal.MUSCLE_BUILDING),
            priceInr = 2499,
            mrpInr = 5555,
            weightLabel = "Gainer + Creatine + Shaker",
            sizeOptions = listOf("Buy 3 Combo Pack"),
            flavorOptions = listOf("Double Chocolate", "Creamy Vanilla"),
            defaultFlavor = "Double Chocolate",
            servingsInfo = "Value Launching Bundle",
            tags = listOf("Weight Gain", "Combo", "T-Shirt Free"),
            imageResId = R.drawable.img_prod_preworkout_1796144122266,
            description = "Muscle Tonik launching value stack combining GNC Pro Weight Gainer with creatine, shaker, and complimentary training T-shirt.",
            benefits = listOf(
                "Complete value stack tailored for calorie surplus goals",
                "Includes Muscle Tonik shaker and complimentary T-shirt while offer lasts"
            ),
            howToUse = "Refer to each included container's printed serving instructions.",
            batchPrefix = "MT-B3-26",
            promoLabel = "NEW ARRIVAL",
            isBestseller = true,
            isTrending = true,
            isLaunchingOffer = true,
            isNew = true,
            freebieBadge = "T-SHIRT FREE"
        ),
        Product(
            id = "mb_creamp_599",
            name = "CreAMP Creatine Monohydrate",
            brand = "MuscleBlaze",
            category = SupplementCategory.CREATINE,
            goals = listOf(TrainingGoal.STRENGTH_POWER, TrainingGoal.MUSCLE_BUILDING),
            priceInr = 599,
            mrpInr = 1299,
            weightLabel = "250 g",
            sizeOptions = listOf("100 g", "250 g"),
            flavorOptions = listOf("Unflavored", "Citrus Blast"),
            defaultFlavor = "Unflavored",
            servingsInfo = "Micronised Creatine",
            tags = listOf("Creatine", "Strength", "Banner Deal"),
            imageResId = R.drawable.img_prod_creatine_1796144123371,
            description = "MuscleBlaze CreAMP Creatine Monohydrate featured in the Muscle Tonik flash showcase starting at ₹599.",
            benefits = listOf(
                "Designed for strength athletes and resistance training routines",
                "Easy daily mixing in water or post-workout shakes"
            ),
            howToUse = "Consume as directed on the MuscleBlaze label along with adequate daily water intake.",
            batchPrefix = "MT-MB-26",
            promoLabel = "BESTSELLER",
            isBestseller = true,
            isTrending = true,
            isLaunchingOffer = true,
            isNew = true
        ),
        Product(
            id = "g4e_1mr_pre",
            name = "1.M.R Ultra Pre-Workout",
            brand = "G4E Nutrition",
            category = SupplementCategory.PRE_WORKOUT,
            goals = listOf(TrainingGoal.STRENGTH_POWER, TrainingGoal.ENDURANCE),
            priceInr = 799,
            mrpInr = 1999,
            weightLabel = "250 g",
            sizeOptions = listOf("250 g"),
            flavorOptions = listOf("Blood Orange", "Blue Raspberry", "Green Apple"),
            defaultFlavor = "Blood Orange",
            servingsInfo = "Concentrated Pre-Workout",
            tags = listOf("Pre-Workout", "Focus", "Energy"),
            imageResId = R.drawable.img_prod_preworkout_1796144122266,
            description = "Concentrated pre-workout matrix formulated for focused, high-intensity training sessions.",
            benefits = listOf(
                "Supports workout drive and training focus",
                "Multiple refreshing fruit flavors"
            ),
            howToUse = "Start by assessing tolerance according to the manufacturer's label directions.",
            batchPrefix = "MT-G4-26",
            promoLabel = "LIMITED OFFER",
            isBestseller = true,
            isTrending = true,
            isLaunchingOffer = true
        ),
        Product(
            id = "on_gold_whey",
            name = "Gold Standard 100% Whey",
            brand = "Optimum Nutrition",
            category = SupplementCategory.WHEY_PROTEIN,
            goals = listOf(TrainingGoal.MUSCLE_BUILDING, TrainingGoal.RECOVERY),
            priceInr = 5699,
            mrpInr = 7499,
            weightLabel = "2 lb / 2 kg",
            sizeOptions = listOf("2 lb", "5 lb"),
            flavorOptions = listOf("Double Rich Chocolate", "Vanilla Ice Cream", "Extreme Milk Choco"),
            defaultFlavor = "Double Rich Chocolate",
            servingsInfo = "Whey Protein Blend",
            tags = listOf("Whey Protein", "Bestseller", "Muscle Building"),
            imageResId = R.drawable.img_prod_whey_1796144121751,
            description = "Optimum Nutrition Gold Standard 100% Whey sourced through authorized distribution channels with batch verification.",
            benefits = listOf(
                "Supports post-workout muscle recovery and daily protein targets",
                "Instantized for smooth mixing in a shaker cup"
            ),
            howToUse = "Mix one scoop in cold water or milk as instructed on the tub.",
            batchPrefix = "MT-ON-26",
            promoLabel = "BESTSELLER",
            isBestseller = true,
            isTrending = true
        ),
        Product(
            id = "dymatize_iso100",
            name = "ISO100 Hydrolyzed Whey Isolate",
            brand = "Dymatize",
            category = SupplementCategory.WHEY_ISOLATE,
            goals = listOf(TrainingGoal.WEIGHT_LOSS, TrainingGoal.MUSCLE_BUILDING, TrainingGoal.RECOVERY),
            priceInr = 7899,
            mrpInr = 9999,
            weightLabel = "5 lb",
            sizeOptions = listOf("3 lb", "5 lb"),
            flavorOptions = listOf("Gourmet Chocolate", "Fruity Pebbles", "Cookies & Cream"),
            defaultFlavor = "Gourmet Chocolate",
            servingsInfo = "Hydrolyzed Whey Isolate",
            tags = listOf("Whey Isolate", "Lean", "Fast Absorbing"),
            imageResId = R.drawable.img_prod_whey_1796144121751,
            description = "Dymatize ISO100 hydrolyzed whey protein isolate tailored for lean nutrition and rapid post-session recovery.",
            benefits = listOf(
                "Fast-digesting hydrolyzed whey protein isolate",
                "Ideal for calorie-conscious and lean cutting phases"
            ),
            howToUse = "Follow the serving guide printed on the Dymatize container.",
            batchPrefix = "MT-DY-26",
            promoLabel = "BESTSELLER",
            isBestseller = true,
            isTrending = true
        ),
        Product(
            id = "on_serious_mass",
            name = "Serious Mass Weight Gainer",
            brand = "Optimum Nutrition",
            category = SupplementCategory.MASS_GAINER,
            goals = listOf(TrainingGoal.WEIGHT_GAIN, TrainingGoal.MUSCLE_BUILDING),
            priceInr = 3299,
            mrpInr = 4599,
            weightLabel = "3 kg",
            sizeOptions = listOf("3 kg", "5.44 kg"),
            flavorOptions = listOf("Chocolate", "Vanilla", "Banana"),
            defaultFlavor = "Chocolate",
            servingsInfo = "High-Calorie Gainer",
            tags = listOf("Mass Gainer", "Weight Gain"),
            imageResId = R.drawable.img_prod_whey_1796144121751,
            description = "Optimum Nutrition Serious Mass crafted to help athletes and hardgainers meet elevated daily calorie and protein targets.",
            benefits = listOf(
                "High-calorie formula designed for structured weight-gain plans",
                "Blends smoothly with milk or water"
            ),
            howToUse = "Use half or full servings between meals or post-workout as directed on label.",
            batchPrefix = "MT-SM-26",
            isBestseller = true
        ),
        Product(
            id = "mb_bcaa_pro",
            name = "BCAA Pro Intra-Workout",
            brand = "MuscleBlaze",
            category = SupplementCategory.BCAA,
            goals = listOf(TrainingGoal.ENDURANCE, TrainingGoal.RECOVERY),
            priceInr = 1099,
            mrpInr = 1899,
            weightLabel = "450 g",
            sizeOptions = listOf("250 g", "450 g"),
            flavorOptions = listOf("Watermelon", "Green Apple", "Fruit Splash"),
            defaultFlavor = "Watermelon",
            servingsInfo = "Intra-Workout Amino Blend",
            tags = listOf("BCAA", "Endurance", "Hydration"),
            imageResId = R.drawable.img_prod_preworkout_1796144122266,
            description = "Refreshing intra-workout BCAA powder formulated to support hydration and endurance across longer gym sessions.",
            benefits = listOf(
                "Designed for sipping during resistance or cardio training",
                "Refreshing fruit flavors with smooth solubility"
            ),
            howToUse = "Mix in chilled water and sip during workouts as printed on the pack.",
            batchPrefix = "MT-BC-26",
            isTrending = true
        ),
        Product(
            id = "g4e_eaa_electrolytes",
            name = "Complete EAA + Electrolytes Matrix",
            brand = "G4E Nutrition",
            category = SupplementCategory.EAA,
            goals = listOf(TrainingGoal.RECOVERY, TrainingGoal.ENDURANCE),
            priceInr = 1199,
            mrpInr = 2199,
            weightLabel = "300 g",
            sizeOptions = listOf("300 g"),
            flavorOptions = listOf("Mango Tang", "Berry Burst"),
            defaultFlavor = "Mango Tang",
            servingsInfo = "Essential Amino Acids + Electrolytes",
            tags = listOf("EAA", "Amino Acids", "Electrolytes"),
            imageResId = R.drawable.img_prod_preworkout_1796144122266,
            description = "Full-spectrum essential amino acids paired with hydration electrolytes for training recovery.",
            benefits = listOf(
                "Supports intra-workout hydration and recovery routines",
                "Zero added table sugar"
            ),
            howToUse = "Follow scoop instructions on the tub during or after exercise.",
            batchPrefix = "MT-EA-26",
            promoLabel = "NEW ARRIVAL",
            isNew = true
        ),
        Product(
            id = "gnc_omega_multi",
            name = "Mega Men Multivitamin & Fish Oil",
            brand = "GNC",
            category = SupplementCategory.VITAMINS,
            goals = listOf(TrainingGoal.GENERAL_WELLNESS, TrainingGoal.RECOVERY),
            priceInr = 1249,
            mrpInr = 2199,
            weightLabel = "90 Softgels",
            sizeOptions = listOf("60 Softgels", "90 Softgels"),
            flavorOptions = listOf("Enteric Coated"),
            defaultFlavor = "Enteric Coated",
            servingsInfo = "Daily Micronutrients & Omega-3",
            tags = listOf("Vitamins", "Fish Oil", "Wellness"),
            imageResId = R.drawable.img_prod_wellness_1796144123199,
            description = "Daily athletic wellness bundle featuring GNC multivitamins and enteric-coated fish oil.",
            benefits = listOf(
                "Supports everyday micronutrient intake for active lifestyles",
                "Enteric coating for comfortable daily digestion"
            ),
            howToUse = "Take with a meal as recommended on the packaging.",
            batchPrefix = "MT-GN-26"
        ),
        Product(
            id = "avvatar_whey",
            name = "100% Performance Whey",
            brand = "Avvatar",
            category = SupplementCategory.WHEY_PROTEIN,
            goals = listOf(TrainingGoal.MUSCLE_BUILDING, TrainingGoal.WEIGHT_GAIN),
            priceInr = 4499,
            mrpInr = 6299,
            weightLabel = "2 kg",
            sizeOptions = listOf("1 kg", "2 kg"),
            flavorOptions = listOf("Malai Kulfi", "Belgian Chocolate", "Cafe Mocha"),
            defaultFlavor = "Malai Kulfi",
            servingsInfo = "Vegetarian Whey Blend",
            tags = listOf("Whey Protein", "Fresh Milk", "Indian Flavors"),
            imageResId = R.drawable.img_prod_whey_1796144121751,
            description = "Avvatar 100% Performance Whey in signature Indian and classic dessert flavors.",
            benefits = listOf(
                "100% vegetarian whey protein formula",
                "Rich, smooth taste in milk or water"
            ),
            howToUse = "Blend 1 scoop post-workout according to tub directions.",
            batchPrefix = "MT-AV-26",
            promoLabel = "NEW ARRIVAL",
            isNew = true
        ),
        Product(
            id = "mb_peanut_butter_bars",
            name = "High-Protein Peanut Butter & Oats Pack",
            brand = "MuscleBlaze",
            category = SupplementCategory.PEANUT_BUTTER,
            goals = listOf(TrainingGoal.WEIGHT_GAIN, TrainingGoal.GENERAL_WELLNESS),
            priceInr = 699,
            mrpInr = 1099,
            weightLabel = "1 kg Jar",
            sizeOptions = listOf("750 g", "1 kg"),
            flavorOptions = listOf("Dark Chocolate Crunchy", "Unsweetened Creamy"),
            defaultFlavor = "Dark Chocolate Crunchy",
            servingsInfo = "Protein-Enriched Spread",
            tags = listOf("Peanut Butter", "Oats", "Protein Bars"),
            imageResId = R.drawable.img_prod_creatine_1796144123371,
            description = "Roasted peanut butter crafted for high-protein breakfasts, oats bowls, and clean calorie-dense shakes.",
            benefits = listOf(
                "Convenient everyday protein snack for home or gym bag",
                "Pairs cleanly with rolled oats or wholegrain toast"
            ),
            howToUse = "Stir natural oil separation if present; enjoy as directed on jar.",
            batchPrefix = "MT-PB-26"
        ),
        Product(
            id = "plant_pea_isolate",
            name = "Organic Plant Protein Isolate",
            brand = "MuscleBlaze",
            category = SupplementCategory.PLANT_PROTEIN,
            goals = listOf(TrainingGoal.GENERAL_WELLNESS, TrainingGoal.WEIGHT_LOSS),
            priceInr = 1899,
            mrpInr = 2899,
            weightLabel = "1 kg",
            sizeOptions = listOf("500 g", "1 kg"),
            flavorOptions = listOf("Rich Chocolate", "Iced Coffee"),
            defaultFlavor = "Rich Chocolate",
            servingsInfo = "Dairy-Free Plant Blend",
            tags = listOf("Plant Protein", "Vegan", "Dairy-Free"),
            imageResId = R.drawable.img_prod_wellness_1796144123199,
            description = "Dairy-free plant protein blend crafted for vegan and lactose-sensitive athletes.",
            benefits = listOf(
                "100% plant-derived protein alternative to dairy whey",
                "Smooth shake texture without heavy dairy feel"
            ),
            howToUse = "Shake with chilled water or plant milk per label instructions.",
            batchPrefix = "MT-PL-26"
        ),
        Product(
            id = "mt_shaker_accessories",
            name = "Muscle Tonik Pro Cyclone Shaker",
            brand = "Muscle Tonik",
            category = SupplementCategory.SHAKERS,
            goals = listOf(TrainingGoal.GENERAL_WELLNESS, TrainingGoal.ENDURANCE),
            priceInr = 349,
            mrpInr = 699,
            weightLabel = "700 ml • Leak-Proof",
            sizeOptions = listOf("700 ml"),
            flavorOptions = listOf("Matte Charcoal + Lime", "Stealth Black"),
            defaultFlavor = "Matte Charcoal + Lime",
            servingsInfo = "BPA-Free Gym Accessory",
            tags = listOf("Shakers", "Accessories", "Gym Gear"),
            imageResId = R.drawable.img_prod_preworkout_1796144122266,
            description = "Official Muscle Tonik 700 ml leak-proof shaker bottle with precision wire whisk for clump-free protein and pre-workout mixing.",
            benefits = listOf(
                "Secure flip cap designed for gym bags",
                "Easy-clean wide mouth with measurement markings"
            ),
            howToUse = "Rinse immediately after protein shakes for lasting freshness.",
            batchPrefix = "MT-SH-26",
            promoLabel = "NEW ARRIVAL",
            isNew = true
        ),
        Product(
            id = "isopure_zero",
            name = "Zero Carb 100% Whey Isolate",
            brand = "Isopure",
            category = SupplementCategory.WHEY_ISOLATE,
            goals = listOf(TrainingGoal.WEIGHT_LOSS, TrainingGoal.RECOVERY),
            priceInr = 6999,
            mrpInr = 8999,
            weightLabel = "3 lb",
            sizeOptions = listOf("1 lb", "3 lb"),
            flavorOptions = listOf("Creamy Vanilla", "Dutch Chocolate", "Unflavored"),
            defaultFlavor = "Creamy Vanilla",
            servingsInfo = "Ultra-Filtered Whey Isolate",
            tags = listOf("Whey Isolate", "Weight Loss", "Zero Sugar"),
            imageResId = R.drawable.img_prod_whey_1796144121751,
            description = "Isopure Zero Carb Whey Protein Isolate tailored for strict lean nutrition protocols.",
            benefits = listOf(
                "Clean whey isolate profile for cutting routines",
                "Available in versatile Unflavored and dessert options"
            ),
            howToUse = "Follow scoop instructions printed on the Isopure label.",
            batchPrefix = "MT-IS-26"
        )
    )

    fun findById(id: String): Product? = products.firstOrNull { it.id == id }
}
