package com.baniachongmart.app.data.repository

import com.baniachongmart.app.data.model.*

object MockDataProvider {

    val fallbackCategories = listOf(
        Category(
            id = 106,
            name = "Fruits",
            slug = "fruits",
            description = "তাজা ও মিষ্টি ফলমূল",
            count = 12,
            image = CategoryImage(
                id = 4477,
                src = "https://baniachongmart.com/wp-content/uploads/2026/11/Orange-1kg-price-320tk-400x400.webp"
            )
        ),
        Category(
            id = 93,
            name = "Grocery & Aromatics",
            slug = "dry-vegetables-aromatics-egg",
            description = "পেঁয়াজ, আদা, রসুন, ডিম ও খোলা মসলা",
            count = 23,
            image = CategoryImage(
                id = 3693,
                src = "https://baniachongmart.com/wp-content/uploads/2026/11/Fresh-Aromatics.png"
            )
        ),
        Category(
            id = 91,
            name = "Baby Care",
            slug = "baby-care",
            description = "শিশুর যত্নে প্রয়োজনীয় পণ্য",
            count = 18,
            image = CategoryImage(
                id = 3689,
                src = "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Care.png"
            )
        ),
        Category(
            id = 95,
            name = "Drinks & Beverage",
            slug = "drinks",
            description = "কোমল পানীয়, চা ও কফি",
            count = 69,
            image = CategoryImage(
                id = 3626,
                src = "https://baniachongmart.com/wp-content/uploads/2026/11/Drinks-Category.png"
            )
        ),
        Category(
            id = 99,
            name = "Appliance",
            slug = "appliance",
            description = "গৃহস্থালি বৈদ্যুতিক সামগ্রী",
            count = 5,
            image = CategoryImage(
                id = 3969,
                src = "https://baniachongmart.com/wp-content/uploads/2026/11/Appliances-Icon.png"
            )
        )
    )

    // Exactly 2 products per category for "সব পণ্য" (Shob Ponno) with attributes
    val fallbackProducts = listOf(
        // 1. Fruits
        Product(
            id = 4485,
            name = "Sweet Malta (মাল্টা)",
            slug = "malta",
            shortDescription = "প্রিমিয়াম মিষ্টি মাল্টা (Malta) - খোসা ছাড়ানো সহজ এবং অত্যন্ত রসালো মাল্টা।",
            description = "ভিটামিন সি ও মিনারেলসে ভরপুর; শরীরের ক্লান্তি দূর করে এবং তাৎক্ষণিক সতেজতা আনে।",
            prices = ProductPrices(price = "15000", regularPrice = "15000", salePrice = "15000"),
            images = listOf(ProductImage(id = 4477, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Orange-1kg-price-320tk.webp")),
            categories = listOf(ProductCategoryRef(id = 106, name = "Fruits", slug = "fruits")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "weight",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "500 Gram", slug = "500 Gram"),
                        AttributeTerm(id = 0, name = "1Kg", slug = "1Kg")
                    )
                )
            ),
            isInStock = true,
            onSale = false
        ),
        Product(
            id = 4479,
            name = "Indian Orange (কমলা)",
            slug = "indian-orange",
            shortDescription = "তাজা ভারতীয় মিষ্টি কমলা - পুষ্টিগুণে ভরপুর।",
            description = "বানিয়াচংয়ে সরাসরি হোম ডেলিভারি। ১০০% সতেজ ও কেমিক্যালমুক্ত।",
            prices = ProductPrices(price = "16000", regularPrice = "16000", salePrice = "16000"),
            images = listOf(ProductImage(id = 4477, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Orange-1kg-price-320tk-400x400.webp")),
            categories = listOf(ProductCategoryRef(id = 106, name = "Fruits", slug = "fruits")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "weight",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "500 Gram", slug = "500 Gram"),
                        AttributeTerm(id = 0, name = "1Kg", slug = "1Kg")
                    )
                )
            ),
            isInStock = true,
            onSale = true
        ),

        // 2. Grocery & Aromatics
        Product(
            id = 3694,
            name = "দেশি পেঁয়াজ (Onion) - ১ কেজি",
            slug = "deshi-onion",
            shortDescription = "রান্নার প্রয়োজনীয় খাঁটি দেশি পেঁয়াজ।",
            description = "উন্নত মানের বাছাইকৃত দেশি পেঁয়াজ, শুকনা ও ভালো মানের।",
            prices = ProductPrices(price = "11000", regularPrice = "12000", salePrice = "11000"),
            images = listOf(ProductImage(id = 3693, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Fresh-Aromatics.png")),
            categories = listOf(ProductCategoryRef(id = 93, name = "Grocery & Aromatics", slug = "dry-vegetables-aromatics-egg")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "weight",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "1 Kg", slug = "1 Kg"),
                        AttributeTerm(id = 0, name = "2 Kg", slug = "2 Kg"),
                        AttributeTerm(id = 0, name = "5 Kg", slug = "5 Kg")
                    )
                )
            ),
            isInStock = true,
            onSale = true
        ),
        Product(
            id = 3695,
            name = "দেশি রসুন (Garlic) - ৫০০ গ্রাম",
            slug = "deshi-garlic",
            shortDescription = "তাজা ও শুকনো দেশি রসুন।",
            description = "রান্নায় চমৎকার সুবাস ও স্বাদ যুক্ত করতে ফ্রেশ রসুন।",
            prices = ProductPrices(price = "12000", regularPrice = "13000", salePrice = "12000"),
            images = listOf(ProductImage(id = 3693, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Fresh-Aromatics.png")),
            categories = listOf(ProductCategoryRef(id = 93, name = "Grocery & Aromatics", slug = "dry-vegetables-aromatics-egg")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "weight",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "250 Gram", slug = "250 Gram"),
                        AttributeTerm(id = 0, name = "500 Gram", slug = "500 Gram"),
                        AttributeTerm(id = 0, name = "1 Kg", slug = "1 Kg")
                    )
                )
            ),
            isInStock = true,
            onSale = false
        ),

        // 3. Baby Care
        Product(
            id = 4436,
            name = "Boots Soltan Kids Protect Lotion 200ml",
            slug = "boots-soltan-kids",
            shortDescription = "শিশুর ত্বকের যত্নে সুরক্ষাকারী লোশন।",
            description = "অ্যালার্জি-মুক্ত ও সুরক্ষিত বেবি কেয়ার লোশন।",
            prices = ProductPrices(price = "95000", regularPrice = "95000", salePrice = "95000"),
            images = listOf(ProductImage(id = 3689, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Care.png")),
            categories = listOf(ProductCategoryRef(id = 91, name = "Baby Care", slug = "baby-care")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "volume",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "200 ml", slug = "200 ml")
                    )
                )
            ),
            isInStock = true,
            onSale = false
        ),
        Product(
            id = 4437,
            name = "Aveeno Baby Daily Care Moisturising Lotion 150ml",
            slug = "aveeno-baby-lotion",
            shortDescription = "শিশুর কোমল ত্বকের দৈনন্দিন যত্নে প্রাকৃতিক ময়েশ্চারাইজিং লোশন।",
            description = "প্রাকৃতিক ওটস নির্যাস সমৃদ্ধ শিশুর নির্ভরযোগ্য স্কিন কেয়ার।",
            prices = ProductPrices(price = "115000", regularPrice = "120000", salePrice = "115000"),
            images = listOf(ProductImage(id = 3689, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Baby-Care.png")),
            categories = listOf(ProductCategoryRef(id = 91, name = "Baby Care", slug = "baby-care")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "volume",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "150 ml", slug = "150 ml")
                    )
                )
            ),
            isInStock = true,
            onSale = true
        ),

        // 4. Drinks & Beverage
        Product(
            id = 3627,
            name = "ফ্রুটিকা রেড গ্রেপ জুস (Frutika Red Grape)",
            slug = "frutika-red-grape",
            shortDescription = "ঠান্ডা ও রিফ্রেশিং রেড গ্রেপ জুস।",
            description = "সুস্বাদু ও স্বাস্থ্যকর ফলের জুস।",
            prices = ProductPrices(price = "4000", regularPrice = "4000", salePrice = "4000"),
            images = listOf(ProductImage(id = 3626, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Drinks-Category.png")),
            categories = listOf(ProductCategoryRef(id = 95, name = "Drinks & Beverage", slug = "drinks")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "volume",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "250 ml", slug = "250 ml"),
                        AttributeTerm(id = 0, name = "500 ml", slug = "500 ml"),
                        AttributeTerm(id = 0, name = "1 Litre", slug = "1 Litre")
                    )
                )
            ),
            isInStock = true,
            onSale = false
        ),
        Product(
            id = 3628,
            name = "এএমএ প্রিমিয়াম কফি (AMA Premium Coffee)",
            slug = "ama-premium-coffee",
            shortDescription = "খাঁটি ব্রাজিলিয়ান কফির চমৎকার সুবাস ও স্বাদ।",
            description = "তৎক্ষণাৎ চাঙা হওয়ার প্রিমিয়াম কফি ব্লেন্ড।",
            prices = ProductPrices(price = "35000", regularPrice = "38000", salePrice = "35000"),
            images = listOf(ProductImage(id = 3626, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Drinks-Category.png")),
            categories = listOf(ProductCategoryRef(id = 95, name = "Drinks & Beverage", slug = "drinks")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "weight",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "100 Gram", slug = "100 Gram"),
                        AttributeTerm(id = 0, name = "200 Gram", slug = "200 Gram")
                    )
                )
            ),
            isInStock = true,
            onSale = true
        ),

        // 5. Appliance
        Product(
            id = 4440,
            name = "Panasonic MX-SS1 3-in-1 Hand Blender",
            slug = "panasonic-hand-blender",
            shortDescription = "রান্নাঘরের প্রয়োজনীয় প্রিমিয়াম হ্যান্ড ব্লেন্ডার।",
            description = "স্মুদি, জুস ও মসলা পেস্ট করার জন্য শক্তিশালী মোটরযুক্ত ব্লেন্ডার।",
            prices = ProductPrices(price = "550000", regularPrice = "580000", salePrice = "550000"),
            images = listOf(ProductImage(id = 3969, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Appliances-Icon.png")),
            categories = listOf(ProductCategoryRef(id = 99, name = "Appliance", slug = "appliance")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "power",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "600 Watt", slug = "600 Watt")
                    )
                )
            ),
            isInStock = true,
            onSale = false
        ),
        Product(
            id = 4441,
            name = "Smart SEK-BL012L 2-in-1 Blender",
            slug = "smart-2in1-blender",
            shortDescription = "সহজে মসলা গুঁড়া ও জুস বানানোর সুবিধাজনক ব্লেন্ডার।",
            description = "টেকসই স্টেইনলেস স্টিল ব্লেড এবং ওভারহিট সুরক্ষা।",
            prices = ProductPrices(price = "280000", regularPrice = "300000", salePrice = "280000"),
            images = listOf(ProductImage(id = 3969, src = "https://baniachongmart.com/wp-content/uploads/2026/11/Appliances-Icon.png")),
            categories = listOf(ProductCategoryRef(id = 99, name = "Appliance", slug = "appliance")),
            attributes = listOf(
                ProductAttribute(
                    id = 0,
                    name = "capacity",
                    terms = listOf(
                        AttributeTerm(id = 0, name = "1.5 Litre", slug = "1.5 Litre")
                    )
                )
            ),
            isInStock = true,
            onSale = true
        )
    )
}
