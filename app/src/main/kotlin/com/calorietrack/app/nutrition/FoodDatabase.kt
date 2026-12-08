package com.calorietrack.app.nutrition

import com.calorietrack.app.model.FoodItem
import com.calorietrack.app.model.PortionUnit

object FoodDatabase {

    val foods: List<FoodItem> = listOf(
        // Grains & Rice & Breads
        FoodItem(
            id = "rice_cooked_white",
            name = "Cooked White Rice",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 130f,
            proteinPer100g = 2.7f,
            carbsPer100g = 28.2f,
            fatPer100g = 0.3f,
            fiberPer100g = 0.4f,
            sugarPer100g = 0.1f,
            sodiumMgPer100g = 1f,
            potassiumMgPer100g = 35f,
            calciumMgPer100g = 10f,
            ironMgPer100g = 0.2f,
            vitaminCMgPer100g = 0f,
            description = "Standard cooked white grain rice (1 medium bowl is ~150g = 195 kcal)"
        ),
        FoodItem(
            id = "rice_cooked_brown",
            name = "Cooked Brown Rice",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 123f,
            proteinPer100g = 2.7f,
            carbsPer100g = 25.6f,
            fatPer100g = 1.0f,
            fiberPer100g = 1.6f,
            sugarPer100g = 0.2f,
            sodiumMgPer100g = 4f,
            potassiumMgPer100g = 86f,
            calciumMgPer100g = 10f,
            ironMgPer100g = 0.56f,
            vitaminCMgPer100g = 0f,
            description = "Whole grain fiber-rich cooked brown rice"
        ),
        FoodItem(
            id = "chicken_biryani",
            name = "Chicken Biryani",
            category = "Mixed Meals",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 180f,
            proteinPer100g = 9.5f,
            carbsPer100g = 21.0f,
            fatPer100g = 6.8f,
            fiberPer100g = 1.2f,
            sugarPer100g = 1.1f,
            sodiumMgPer100g = 320f,
            potassiumMgPer100g = 175f,
            calciumMgPer100g = 24f,
            ironMgPer100g = 1.1f,
            vitaminCMgPer100g = 2.0f,
            description = "Fragrant spiced basmati rice with chicken (1 plate/bowl ~250g = 450 kcal)"
        ),
        FoodItem(
            id = "roti_chapati",
            name = "Wheat Roti / Chapati",
            category = "Grains",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 2.0f,
            caloriesPer100g = 260f,
            proteinPer100g = 9.0f,
            carbsPer100g = 51.0f,
            fatPer100g = 3.5f,
            fiberPer100g = 4.0f,
            sugarPer100g = 1.2f,
            sodiumMgPer100g = 190f,
            potassiumMgPer100g = 180f,
            calciumMgPer100g = 28f,
            ironMgPer100g = 2.5f,
            vitaminCMgPer100g = 0f,
            description = "1 medium homemade whole wheat roti is ~40g (104 kcal)"
        ),
        FoodItem(
            id = "bread_whole_wheat",
            name = "Whole Wheat Bread",
            category = "Grains",
            defaultServingUnit = PortionUnit.SLICES,
            defaultServingQuantity = 2.0f,
            caloriesPer100g = 247f,
            proteinPer100g = 13.0f,
            carbsPer100g = 41.0f,
            fatPer100g = 3.4f,
            fiberPer100g = 6.0f,
            sugarPer100g = 4.3f,
            sodiumMgPer100g = 450f,
            potassiumMgPer100g = 250f,
            calciumMgPer100g = 107f,
            ironMgPer100g = 2.5f,
            vitaminCMgPer100g = 0f,
            description = "1 standard slice is ~35g (86 kcal)"
        ),
        FoodItem(
            id = "rolled_oats",
            name = "Rolled Oats / Oatmeal",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 150f,
            proteinPer100g = 5.0f,
            carbsPer100g = 26.0f,
            fatPer100g = 2.5f,
            fiberPer100g = 4.0f,
            sugarPer100g = 0.8f,
            sodiumMgPer100g = 49f,
            potassiumMgPer100g = 160f,
            calciumMgPer100g = 21f,
            ironMgPer100g = 1.8f,
            vitaminCMgPer100g = 0f,
            description = "Cooked oats with water or milk (1 bowl ~180g)"
        ),
        FoodItem(
            id = "cooked_pasta",
            name = "Cooked Pasta / Spaghetti",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 158f,
            proteinPer100g = 5.8f,
            carbsPer100g = 31.0f,
            fatPer100g = 0.9f,
            fiberPer100g = 1.8f,
            sugarPer100g = 0.6f,
            sodiumMgPer100g = 6f,
            potassiumMgPer100g = 44f,
            calciumMgPer100g = 7f,
            ironMgPer100g = 1.3f,
            vitaminCMgPer100g = 0f,
            description = "Boiled pasta (1 plate/bowl ~180g = 284 kcal)"
        ),
        FoodItem(
            id = "noodles_ramen",
            name = "Noodles / Ramen",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 140f,
            proteinPer100g = 4.5f,
            carbsPer100g = 24.0f,
            fatPer100g = 3.0f,
            fiberPer100g = 1.2f,
            sugarPer100g = 1.2f,
            sodiumMgPer100g = 480f,
            potassiumMgPer100g = 90f,
            calciumMgPer100g = 14f,
            ironMgPer100g = 1.1f,
            vitaminCMgPer100g = 0.5f,
            description = "1 bowl cooked noodles ~200g"
        ),

        // Proteins & Meat & Eggs
        FoodItem(
            id = "chicken_breast_grilled",
            name = "Grilled Chicken Breast",
            category = "Poultry",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 165f,
            proteinPer100g = 31.0f,
            carbsPer100g = 0.0f,
            fatPer100g = 3.6f,
            fiberPer100g = 0f,
            sugarPer100g = 0f,
            sodiumMgPer100g = 74f,
            potassiumMgPer100g = 256f,
            calciumMgPer100g = 15f,
            ironMgPer100g = 1.0f,
            vitaminCMgPer100g = 0f,
            description = "Lean grilled chicken fillet (~150g is 248 kcal, 46g protein)"
        ),
        FoodItem(
            id = "boiled_egg",
            name = "Boiled Whole Egg",
            category = "Eggs",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 2.0f,
            caloriesPer100g = 155f,
            proteinPer100g = 13.0f,
            carbsPer100g = 1.1f,
            fatPer100g = 11.0f,
            fiberPer100g = 0f,
            sugarPer100g = 1.1f,
            sodiumMgPer100g = 124f,
            potassiumMgPer100g = 126f,
            calciumMgPer100g = 50f,
            ironMgPer100g = 1.2f,
            vitaminCMgPer100g = 0f,
            description = "1 large egg is ~50g (78 kcal, 6.5g protein)"
        ),
        FoodItem(
            id = "egg_omelette",
            name = "Egg Omelette / Scrambled",
            category = "Eggs",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 190f,
            proteinPer100g = 12.0f,
            carbsPer100g = 1.5f,
            fatPer100g = 15.0f,
            fiberPer100g = 0.2f,
            sugarPer100g = 1.2f,
            sodiumMgPer100g = 240f,
            potassiumMgPer100g = 138f,
            calciumMgPer100g = 56f,
            ironMgPer100g = 1.4f,
            vitaminCMgPer100g = 1.5f,
            description = "2-egg omelette cooked with touch of oil (~100g = 190 kcal)"
        ),
        FoodItem(
            id = "salmon_fillet",
            name = "Baked / Grilled Salmon",
            category = "Fish",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 208f,
            proteinPer100g = 20.4f,
            carbsPer100g = 0.0f,
            fatPer100g = 13.0f,
            fiberPer100g = 0f,
            sugarPer100g = 0f,
            sodiumMgPer100g = 59f,
            potassiumMgPer100g = 363f,
            calciumMgPer100g = 12f,
            ironMgPer100g = 0.8f,
            vitaminCMgPer100g = 3.9f,
            description = "Rich in omega-3 healthy fats (~150g fillet)"
        ),
        FoodItem(
            id = "paneer_cottage_cheese",
            name = "Fresh Paneer (Cottage Cheese)",
            category = "Dairy",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 0.7f,
            caloriesPer100g = 265f,
            proteinPer100g = 18.3f,
            carbsPer100g = 3.4f,
            fatPer100g = 20.8f,
            fiberPer100g = 0f,
            sugarPer100g = 2.6f,
            sodiumMgPer100g = 18f,
            potassiumMgPer100g = 104f,
            calciumMgPer100g = 480f,
            ironMgPer100g = 0.2f,
            vitaminCMgPer100g = 0f,
            description = "Indian cottage cheese"
        ),
        FoodItem(
            id = "dal_lentils_yellow",
            name = "Yellow Lentil Dal (Cooked)",
            category = "Legumes",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 116f,
            proteinPer100g = 9.0f,
            carbsPer100g = 20.0f,
            fatPer100g = 1.8f,
            fiberPer100g = 4.2f,
            sugarPer100g = 1.5f,
            sodiumMgPer100g = 240f,
            potassiumMgPer100g = 369f,
            calciumMgPer100g = 19f,
            ironMgPer100g = 3.3f,
            vitaminCMgPer100g = 1.5f,
            description = "Cooked toor or moong dal (1 bowl ~ 200g = 232 kcal)"
        ),
        FoodItem(
            id = "chickpeas_chana",
            name = "Cooked Chickpeas (Chana)",
            category = "Legumes",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 164f,
            proteinPer100g = 8.9f,
            carbsPer100g = 27.4f,
            fatPer100g = 2.6f,
            fiberPer100g = 7.6f,
            sugarPer100g = 4.8f,
            sodiumMgPer100g = 180f,
            potassiumMgPer100g = 291f,
            calciumMgPer100g = 49f,
            ironMgPer100g = 2.9f,
            vitaminCMgPer100g = 1.3f
        ),

        // Fruits
        FoodItem(
            id = "banana",
            name = "Fresh Banana",
            category = "Fruits",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 89f,
            proteinPer100g = 1.1f,
            carbsPer100g = 22.8f,
            fatPer100g = 0.3f,
            fiberPer100g = 2.6f,
            sugarPer100g = 12.2f,
            sodiumMgPer100g = 1f,
            potassiumMgPer100g = 358f,
            calciumMgPer100g = 5f,
            ironMgPer100g = 0.3f,
            vitaminCMgPer100g = 8.7f,
            description = "1 medium banana is ~118g (105 kcal)"
        ),
        FoodItem(
            id = "apple",
            name = "Fresh Apple",
            category = "Fruits",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 52f,
            proteinPer100g = 0.3f,
            carbsPer100g = 13.8f,
            fatPer100g = 0.2f,
            fiberPer100g = 2.4f,
            sugarPer100g = 10.4f,
            sodiumMgPer100g = 1f,
            potassiumMgPer100g = 107f,
            calciumMgPer100g = 6f,
            ironMgPer100g = 0.1f,
            vitaminCMgPer100g = 4.6f,
            description = "1 medium apple is ~180g (95 kcal)"
        ),
        FoodItem(
            id = "orange_citrus",
            name = "Fresh Orange",
            category = "Fruits",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 47f,
            proteinPer100g = 0.9f,
            carbsPer100g = 11.8f,
            fatPer100g = 0.1f,
            fiberPer100g = 2.4f,
            sugarPer100g = 9.4f,
            sodiumMgPer100g = 0f,
            potassiumMgPer100g = 181f,
            calciumMgPer100g = 40f,
            ironMgPer100g = 0.1f,
            vitaminCMgPer100g = 53.2f,
            description = "1 medium orange ~130g (62 kcal)"
        ),
        FoodItem(
            id = "mango_fresh",
            name = "Fresh Mango Slices",
            category = "Fruits",
            defaultServingUnit = PortionUnit.CUPS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 60f,
            proteinPer100g = 0.8f,
            carbsPer100g = 15.0f,
            fatPer100g = 0.4f,
            fiberPer100g = 1.6f,
            sugarPer100g = 13.7f,
            sodiumMgPer100g = 1f,
            potassiumMgPer100g = 168f,
            calciumMgPer100g = 11f,
            ironMgPer100g = 0.2f,
            vitaminCMgPer100g = 36.4f,
            description = "Sweet fresh mango (1 cup ~165g = 99 kcal)"
        ),

        // Vegetables & Salads
        FoodItem(
            id = "mixed_green_salad",
            name = "Fresh Green Salad",
            category = "Vegetables",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 20f,
            proteinPer100g = 1.2f,
            carbsPer100g = 3.6f,
            fatPer100g = 0.2f,
            fiberPer100g = 1.8f,
            sugarPer100g = 1.5f,
            sodiumMgPer100g = 25f,
            potassiumMgPer100g = 195f,
            calciumMgPer100g = 24f,
            ironMgPer100g = 0.7f,
            vitaminCMgPer100g = 14.0f,
            description = "Cucumber, lettuce, tomatoes, carrots"
        ),
        FoodItem(
            id = "boiled_potatoes",
            name = "Boiled / Mashed Potatoes",
            category = "Vegetables",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 87f,
            proteinPer100g = 1.9f,
            carbsPer100g = 20.1f,
            fatPer100g = 0.1f,
            fiberPer100g = 1.8f,
            sugarPer100g = 0.9f,
            sodiumMgPer100g = 4f,
            potassiumMgPer100g = 379f,
            calciumMgPer100g = 5f,
            ironMgPer100g = 0.3f,
            vitaminCMgPer100g = 13.0f,
            description = "1 medium potato ~150g (130 kcal)"
        ),
        FoodItem(
            id = "broccoli_steamed",
            name = "Steamed Broccoli",
            category = "Vegetables",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 35f,
            proteinPer100g = 2.4f,
            carbsPer100g = 7.2f,
            fatPer100g = 0.4f,
            fiberPer100g = 3.3f,
            sugarPer100g = 1.4f,
            sodiumMgPer100g = 41f,
            potassiumMgPer100g = 293f,
            calciumMgPer100g = 40f,
            ironMgPer100g = 0.7f,
            vitaminCMgPer100g = 64.9f
        ),

        // Common Snacks & Fast Meals
        FoodItem(
            id = "pizza_slice",
            name = "Pizza Slice (Cheese / Veg)",
            category = "Fast Food",
            defaultServingUnit = PortionUnit.SLICES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 266f,
            proteinPer100g = 11.0f,
            carbsPer100g = 33.0f,
            fatPer100g = 10.0f,
            fiberPer100g = 2.3f,
            sugarPer100g = 3.6f,
            sodiumMgPer100g = 598f,
            potassiumMgPer100g = 172f,
            calciumMgPer100g = 188f,
            ironMgPer100g = 2.5f,
            vitaminCMgPer100g = 1.4f,
            description = "1 regular slice is ~107g (285 kcal)"
        ),
        FoodItem(
            id = "burger_sandwich",
            name = "Burger / Veg Sandwich",
            category = "Fast Food",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 250f,
            proteinPer100g = 12.0f,
            carbsPer100g = 30.0f,
            fatPer100g = 9.0f,
            fiberPer100g = 2.0f,
            sugarPer100g = 4.5f,
            sodiumMgPer100g = 510f,
            potassiumMgPer100g = 210f,
            calciumMgPer100g = 95f,
            ironMgPer100g = 2.1f,
            vitaminCMgPer100g = 2.0f,
            description = "1 standard burger/sandwich ~160g = 400 kcal"
        ),

        // Dairy & Beverages
        FoodItem(
            id = "greek_yogurt_plain",
            name = "Plain Greek Yogurt / Curd",
            category = "Dairy",
            defaultServingUnit = PortionUnit.CUPS,
            defaultServingQuantity = 0.75f,
            caloriesPer100g = 59f,
            proteinPer100g = 10.0f,
            carbsPer100g = 3.6f,
            fatPer100g = 0.4f,
            fiberPer100g = 0f,
            sugarPer100g = 3.2f,
            sodiumMgPer100g = 36f,
            potassiumMgPer100g = 141f,
            calciumMgPer100g = 110f,
            ironMgPer100g = 0.1f,
            vitaminCMgPer100g = 0f,
            description = "High protein yogurt / curd"
        ),
        FoodItem(
            id = "milk_whole",
            name = "Cow's Milk (Glass)",
            category = "Dairy",
            defaultServingUnit = PortionUnit.CUPS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 62f,
            proteinPer100g = 3.2f,
            carbsPer100g = 4.8f,
            fatPer100g = 3.3f,
            fiberPer100g = 0f,
            sugarPer100g = 5.0f,
            sodiumMgPer100g = 43f,
            potassiumMgPer100g = 150f,
            calciumMgPer100g = 123f,
            ironMgPer100g = 0f,
            vitaminCMgPer100g = 0f,
            description = "1 glass/cup is ~240ml = 149 kcal"
        ),
        FoodItem(
            id = "milk_tea_chai",
            name = "Indian Milk Tea (Chai)",
            category = "Beverages",
            defaultServingUnit = PortionUnit.CUPS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 65f,
            proteinPer100g = 2.0f,
            carbsPer100g = 9.0f,
            fatPer100g = 2.4f,
            fiberPer100g = 0f,
            sugarPer100g = 6.5f,
            sodiumMgPer100g = 22f,
            potassiumMgPer100g = 85f,
            calciumMgPer100g = 55f,
            ironMgPer100g = 0.1f,
            vitaminCMgPer100g = 0f,
            description = "1 standard teacup ~150ml (98 kcal)"
        ),
        FoodItem(
            id = "black_coffee",
            name = "Black Coffee",
            category = "Beverages",
            defaultServingUnit = PortionUnit.CUPS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 2f,
            proteinPer100g = 0.1f,
            carbsPer100g = 0.3f,
            fatPer100g = 0.0f,
            fiberPer100g = 0f,
            sugarPer100g = 0f,
            sodiumMgPer100g = 2f,
            potassiumMgPer100g = 49f,
            calciumMgPer100g = 2f,
            ironMgPer100g = 0f,
            vitaminCMgPer100g = 0f,
            description = "Zero sugar black coffee"
        ),

        // Popular Indian & Everyday Meals
        FoodItem(
            id = "fried_rice_pulao",
            name = "Veg Pulao / Fried Rice",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 165f,
            proteinPer100g = 3.8f,
            carbsPer100g = 27.0f,
            fatPer100g = 4.6f,
            fiberPer100g = 1.5f,
            sugarPer100g = 1.2f,
            sodiumMgPer100g = 290f,
            potassiumMgPer100g = 110f,
            calciumMgPer100g = 18f,
            ironMgPer100g = 0.9f,
            vitaminCMgPer100g = 4.5f,
            description = "Cooked rice tossed with veggies & light oil"
        ),
        FoodItem(
            id = "khichdi_moong",
            name = "Moong Dal Khichdi",
            category = "Mixed Meals",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 128f,
            proteinPer100g = 4.5f,
            carbsPer100g = 21.0f,
            fatPer100g = 2.6f,
            fiberPer100g = 2.4f,
            sugarPer100g = 0.8f,
            sodiumMgPer100g = 220f,
            potassiumMgPer100g = 165f,
            calciumMgPer100g = 16f,
            ironMgPer100g = 1.4f,
            vitaminCMgPer100g = 1.0f,
            description = "Comfort rice & lentil dish"
        ),
        FoodItem(
            id = "rajma_chawal",
            name = "Rajma Chawal (Kidney Beans & Rice)",
            category = "Mixed Meals",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 148f,
            proteinPer100g = 5.4f,
            carbsPer100g = 24.5f,
            fatPer100g = 3.1f,
            fiberPer100g = 4.0f,
            sugarPer100g = 1.8f,
            sodiumMgPer100g = 270f,
            potassiumMgPer100g = 240f,
            calciumMgPer100g = 28f,
            ironMgPer100g = 2.1f,
            vitaminCMgPer100g = 2.5f,
            description = "Red kidney bean curry served with steamed rice"
        ),
        FoodItem(
            id = "poha_flattened_rice",
            name = "Kanda Poha (Flattened Rice)",
            category = "Grains",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 158f,
            proteinPer100g = 3.2f,
            carbsPer100g = 29.0f,
            fatPer100g = 3.2f,
            fiberPer100g = 1.8f,
            sugarPer100g = 1.5f,
            sodiumMgPer100g = 240f,
            potassiumMgPer100g = 130f,
            calciumMgPer100g = 15f,
            ironMgPer100g = 3.2f,
            vitaminCMgPer100g = 5.0f,
            description = "Light breakfast flattened rice with peanuts & onion"
        ),
        FoodItem(
            id = "masala_dosa",
            name = "Masala Dosa",
            category = "Mixed Meals",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 205f,
            proteinPer100g = 4.5f,
            carbsPer100g = 31.0f,
            fatPer100g = 6.8f,
            fiberPer100g = 2.0f,
            sugarPer100g = 1.4f,
            sodiumMgPer100g = 310f,
            potassiumMgPer100g = 190f,
            calciumMgPer100g = 20f,
            ironMgPer100g = 1.2f,
            vitaminCMgPer100g = 4.0f,
            description = "Crispy fermented rice crepe with potato filling"
        ),
        FoodItem(
            id = "idli_steamed",
            name = "Steamed Idli",
            category = "Grains",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 2.0f,
            caloriesPer100g = 146f,
            proteinPer100g = 4.0f,
            carbsPer100g = 30.0f,
            fatPer100g = 0.6f,
            fiberPer100g = 1.2f,
            sugarPer100g = 0.4f,
            sodiumMgPer100g = 210f,
            potassiumMgPer100g = 90f,
            calciumMgPer100g = 18f,
            ironMgPer100g = 0.8f,
            vitaminCMgPer100g = 0f,
            description = "1 medium idli ~40g (58 kcal)"
        ),
        FoodItem(
            id = "aloo_paratha",
            name = "Stuffed Aloo Paratha",
            category = "Grains",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 290f,
            proteinPer100g = 6.2f,
            carbsPer100g = 42.0f,
            fatPer100g = 10.5f,
            fiberPer100g = 3.2f,
            sugarPer100g = 1.4f,
            sodiumMgPer100g = 340f,
            potassiumMgPer100g = 220f,
            calciumMgPer100g = 24f,
            ironMgPer100g = 1.8f,
            vitaminCMgPer100g = 3.5f,
            description = "Whole wheat stuffed flatbread cooked with ghee/oil"
        ),
        FoodItem(
            id = "paneer_curry",
            name = "Paneer Butter Masala / Curry",
            category = "Dairy",
            defaultServingUnit = PortionUnit.BOWLS,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 215f,
            proteinPer100g = 8.5f,
            carbsPer100g = 7.0f,
            fatPer100g = 17.0f,
            fiberPer100g = 1.4f,
            sugarPer100g = 3.2f,
            sodiumMgPer100g = 380f,
            potassiumMgPer100g = 210f,
            calciumMgPer100g = 210f,
            ironMgPer100g = 0.9f,
            vitaminCMgPer100g = 4.5f,
            description = "Rich cottage cheese tomato gravy"
        ),
        FoodItem(
            id = "samosa_snack",
            name = "Samosa / Fried Snack",
            category = "Fast Food",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = 308f,
            proteinPer100g = 5.0f,
            carbsPer100g = 35.0f,
            fatPer100g = 16.5f,
            fiberPer100g = 2.2f,
            sugarPer100g = 1.8f,
            sodiumMgPer100g = 410f,
            potassiumMgPer100g = 200f,
            calciumMgPer100g = 18f,
            ironMgPer100g = 1.5f,
            vitaminCMgPer100g = 4.0f,
            description = "Crispy pastry with spiced potato filling"
        ),
        FoodItem(
            id = "momos_dumplings",
            name = "Steamed Momos / Dumplings",
            category = "Fast Food",
            defaultServingUnit = PortionUnit.PIECES,
            defaultServingQuantity = 6.0f,
            caloriesPer100g = 185f,
            proteinPer100g = 6.5f,
            carbsPer100g = 28.0f,
            fatPer100g = 5.0f,
            fiberPer100g = 1.5f,
            sugarPer100g = 1.4f,
            sodiumMgPer100g = 420f,
            potassiumMgPer100g = 140f,
            calciumMgPer100g = 20f,
            ironMgPer100g = 1.1f,
            vitaminCMgPer100g = 2.0f,
            description = "Steamed stuffed dumplings"
        )
    )

    fun search(query: String): List<FoodItem> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return foods
        return foods.filter {
            it.name.lowercase().contains(clean) ||
                it.category.lowercase().contains(clean) ||
                it.description.lowercase().contains(clean)
        }
    }

    fun findById(id: String): FoodItem? {
        return foods.find { it.id == id }
    }

    /**
     * Intelligent mapping from ML Kit vision labels to FoodDatabase items
     */
    fun findBestMatchForLabels(labels: List<String>): FoodItem? {
        if (labels.isEmpty()) return null

        val labelString = labels.joinToString(" ").lowercase()

        if (labelString.contains("banana")) return findById("banana")
        if (labelString.contains("apple")) return findById("apple")
        if (labelString.contains("orange") || labelString.contains("citrus")) return findById("orange_citrus")
        if (labelString.contains("mango")) return findById("mango_fresh")
        if (labelString.contains("pizza")) return findById("pizza_slice")
        if (labelString.contains("burger") || labelString.contains("hamburger") || labelString.contains("sandwich")) return findById("burger_sandwich")
        if (labelString.contains("rice") || labelString.contains("biryani") || labelString.contains("pilaf")) {
            return if (labelString.contains("biryani")) findById("chicken_biryani") else findById("rice_cooked_white")
        }
        if (labelString.contains("bread") || labelString.contains("toast") || labelString.contains("bagel")) return findById("bread_whole_wheat")
        if (labelString.contains("roti") || labelString.contains("chapati") || labelString.contains("flatbread") || labelString.contains("tortilla")) return findById("roti_chapati")
        if (labelString.contains("egg") || labelString.contains("boiled egg")) return findById("boiled_egg")
        if (labelString.contains("omelet") || labelString.contains("omelette")) return findById("egg_omelette")
        if (labelString.contains("chicken") || labelString.contains("poultry") || labelString.contains("roast chicken")) return findById("chicken_breast_grilled")
        if (labelString.contains("salmon") || labelString.contains("fish") || labelString.contains("seafood")) return findById("salmon_fillet")
        if (labelString.contains("pasta") || labelString.contains("spaghetti") || labelString.contains("macaroni")) return findById("cooked_pasta")
        if (labelString.contains("noodle") || labelString.contains("ramen")) return findById("noodles_ramen")
        if (labelString.contains("salad") || labelString.contains("leaf vegetable") || labelString.contains("lettuce")) return findById("mixed_green_salad")
        if (labelString.contains("potato") || labelString.contains("french fries")) return findById("boiled_potatoes")
        if (labelString.contains("broccoli")) return findById("broccoli_steamed")
        if (labelString.contains("soup") || labelString.contains("broth") || labelString.contains("stew") || labelString.contains("curry")) return findById("dal_lentils_yellow")
        if (labelString.contains("oat") || labelString.contains("porridge") || labelString.contains("cereal")) return findById("rolled_oats")
        if (labelString.contains("coffee") || labelString.contains("espresso")) return findById("black_coffee")
        if (labelString.contains("tea") || labelString.contains("chai")) return findById("milk_tea_chai")
        if (labelString.contains("milk") || labelString.contains("dairy")) return findById("milk_whole")
        if (labelString.contains("yogurt") || labelString.contains("curd")) return findById("greek_yogurt_plain")

        for (label in labels) {
            val match = foods.firstOrNull { it.name.lowercase().contains(label.lowercase()) || it.category.lowercase().contains(label.lowercase()) }
            if (match != null) return match
        }

        return null
    }

    fun getRelatedFoods(food: FoodItem): List<FoodItem> {
        val sameCategory = foods.filter { it.category == food.category && it.id != food.id }
        val commonPairs = when (food.id) {
            "rice_cooked_white" -> listOf("rice_cooked_brown", "fried_rice_pulao", "chicken_biryani", "khichdi_moong", "rajma_chawal")
            "rice_cooked_brown" -> listOf("rice_cooked_white", "fried_rice_pulao", "khichdi_moong", "chicken_biryani", "rolled_oats")
            "fried_rice_pulao" -> listOf("rice_cooked_white", "chicken_biryani", "khichdi_moong", "rajma_chawal", "noodles_ramen")
            "chicken_biryani" -> listOf("fried_rice_pulao", "rice_cooked_white", "rajma_chawal", "chicken_breast_grilled")
            "khichdi_moong" -> listOf("rice_cooked_white", "dal_lentils_yellow", "poha_flattened_rice", "rajma_chawal")
            "rajma_chawal" -> listOf("dal_lentils_yellow", "rice_cooked_white", "chickpeas_chana", "khichdi_moong")
            "poha_flattened_rice" -> listOf("idli_steamed", "masala_dosa", "rolled_oats", "khichdi_moong")
            "masala_dosa" -> listOf("idli_steamed", "poha_flattened_rice", "aloo_paratha", "roti_chapati")
            "idli_steamed" -> listOf("masala_dosa", "poha_flattened_rice", "rolled_oats", "dal_lentils_yellow")
            "roti_chapati" -> listOf("aloo_paratha", "bread_whole_wheat", "dal_lentils_yellow", "paneer_curry")
            "aloo_paratha" -> listOf("roti_chapati", "masala_dosa", "paneer_curry", "greek_yogurt_plain")
            "bread_whole_wheat" -> listOf("roti_chapati", "burger_sandwich", "rolled_oats", "boiled_egg")
            "dal_lentils_yellow" -> listOf("rajma_chawal", "chickpeas_chana", "rice_cooked_white", "roti_chapati")
            "paneer_curry" -> listOf("paneer_cottage_cheese", "dal_lentils_yellow", "roti_chapati", "chicken_breast_grilled")
            "chicken_breast_grilled" -> listOf("chicken_biryani", "salmon_fillet", "boiled_egg", "egg_omelette")
            "boiled_egg" -> listOf("egg_omelette", "chicken_breast_grilled", "bread_whole_wheat", "milk_whole")
            "egg_omelette" -> listOf("boiled_egg", "bread_whole_wheat", "roti_chapati", "milk_whole")
            "banana" -> listOf("apple", "orange_citrus", "mango_fresh", "rolled_oats")
            "apple" -> listOf("banana", "orange_citrus", "mango_fresh", "mixed_green_salad")
            "pizza_slice" -> listOf("burger_sandwich", "cooked_pasta", "samosa_snack", "momos_dumplings")
            "burger_sandwich" -> listOf("pizza_slice", "samosa_snack", "bread_whole_wheat", "cooked_pasta")
            "samosa_snack" -> listOf("momos_dumplings", "burger_sandwich", "aloo_paratha", "milk_tea_chai")
            "momos_dumplings" -> listOf("samosa_snack", "noodles_ramen", "cooked_pasta", "burger_sandwich")
            "mixed_green_salad" -> listOf("broccoli_steamed", "apple", "boiled_potatoes")
            "milk_tea_chai" -> listOf("black_coffee", "milk_whole", "samosa_snack", "bread_whole_wheat")
            "black_coffee" -> listOf("milk_tea_chai", "milk_whole")
            else -> emptyList()
        }.mapNotNull { findById(it) }

        val combined = (commonPairs + sameCategory).distinctBy { it.id }.filter { it.id != food.id }
        return if (combined.isNotEmpty()) combined.take(6) else foods.filter { it.id != food.id }.take(6)
    }

    /**
     * Synchronous local lookup or realistic macro + micronutrient estimate for offline / instant display.
     */
    fun findOrCreateFood(name: String): FoodItem {
        val trimmed = name.trim()
        val exactOrFuzzy = foods.firstOrNull {
            it.name.equals(trimmed, ignoreCase = true) ||
                it.name.contains(trimmed, ignoreCase = true) ||
                trimmed.contains(it.name, ignoreCase = true)
        }
        if (exactOrFuzzy != null) return exactOrFuzzy

        val lower = trimmed.lowercase()
        val keywordAliasMatch = when {
            lower.contains("biryani") -> findById("chicken_biryani")
            lower.contains("pulao") || lower.contains("fried rice") -> findById("fried_rice_pulao")
            lower.contains("khichdi") -> findById("khichdi_moong")
            lower.contains("rajma") -> findById("rajma_chawal")
            lower.contains("poha") -> findById("poha_flattened_rice")
            lower.contains("dosa") -> findById("masala_dosa")
            lower.contains("idli") -> findById("idli_steamed")
            lower.contains("paratha") -> findById("aloo_paratha")
            lower.contains("paneer") -> findById("paneer_curry")
            lower.contains("samosa") -> findById("samosa_snack")
            lower.contains("momo") || lower.contains("dumpling") -> findById("momos_dumplings")
            lower.contains("roti") || lower.contains("chapati") -> findById("roti_chapati")
            lower.contains("dal") || lower.contains("lentil") -> findById("dal_lentils_yellow")
            lower.contains("rice") -> findById("rice_cooked_white")
            else -> null
        }
        if (keywordAliasMatch != null && trimmed.length < 30) {
            return keywordAliasMatch
        }

        val isGrainOrRice = lower.contains("rice") || lower.contains("chawal") || lower.contains("khichdi") || lower.contains("poha") || lower.contains("upma") || lower.contains("dosa") || lower.contains("idli") || lower.contains("grain")
        val isBread = lower.contains("roti") || lower.contains("paratha") || lower.contains("naan") || lower.contains("puri") || lower.contains("bread") || lower.contains("chapati")
        val isCurryOrDal = lower.contains("dal") || lower.contains("curry") || lower.contains("gravy") || lower.contains("sabzi") || lower.contains("soup") || lower.contains("rajma") || lower.contains("chole")
        val isSweetOrFruit = lower.contains("apple") || lower.contains("sweet") || lower.contains("kheer") || lower.contains("dessert") || lower.contains("fruit") || lower.contains("cake")

        return when {
            isGrainOrRice -> FoodItem(
                id = "custom_${lower.replace(" ", "_")}",
                name = trimmed.replaceFirstChar { it.uppercase() },
                category = "Grain / Meal",
                defaultServingUnit = PortionUnit.BOWLS,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = 150f, proteinPer100g = 3.5f, carbsPer100g = 30f, fatPer100g = 1.5f,
                fiberPer100g = 1.6f, sugarPer100g = 1.0f, sodiumMgPer100g = 210f,
                potassiumMgPer100g = 110f, calciumMgPer100g = 16f, ironMgPer100g = 1.1f, vitaminCMgPer100g = 1.0f,
                description = "Estimated grain nutrition for $trimmed"
            )
            isBread -> FoodItem(
                id = "custom_${lower.replace(" ", "_")}",
                name = trimmed.replaceFirstChar { it.uppercase() },
                category = "Bread / Flatbread",
                defaultServingUnit = PortionUnit.PIECES,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = 270f, proteinPer100g = 8f, carbsPer100g = 48f, fatPer100g = 5f,
                fiberPer100g = 3.5f, sugarPer100g = 2.0f, sodiumMgPer100g = 280f,
                potassiumMgPer100g = 175f, calciumMgPer100g = 30f, ironMgPer100g = 2.0f, vitaminCMgPer100g = 0f,
                description = "Estimated flatbread nutrition for $trimmed"
            )
            isCurryOrDal -> FoodItem(
                id = "custom_${lower.replace(" ", "_")}",
                name = trimmed.replaceFirstChar { it.uppercase() },
                category = "Curry / Stew",
                defaultServingUnit = PortionUnit.BOWLS,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = 135f, proteinPer100g = 6.5f, carbsPer100g = 16f, fatPer100g = 4.8f,
                fiberPer100g = 3.2f, sugarPer100g = 2.5f, sodiumMgPer100g = 310f,
                potassiumMgPer100g = 250f, calciumMgPer100g = 32f, ironMgPer100g = 2.2f, vitaminCMgPer100g = 4.0f,
                description = "Estimated curry nutrition for $trimmed"
            )
            isSweetOrFruit -> FoodItem(
                id = "custom_${lower.replace(" ", "_")}",
                name = trimmed.replaceFirstChar { it.uppercase() },
                category = "Fruit / Dessert",
                defaultServingUnit = PortionUnit.CUPS,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = 120f, proteinPer100g = 1.5f, carbsPer100g = 26f, fatPer100g = 2f,
                fiberPer100g = 2.0f, sugarPer100g = 16.0f, sodiumMgPer100g = 25f,
                potassiumMgPer100g = 170f, calciumMgPer100g = 22f, ironMgPer100g = 0.4f, vitaminCMgPer100g = 12.0f,
                description = "Estimated nutrition for $trimmed"
            )
            else -> FoodItem(
                id = "custom_${lower.replace(" ", "_")}",
                name = trimmed.replaceFirstChar { it.uppercase() },
                category = "Custom Meal",
                defaultServingUnit = PortionUnit.BOWLS,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = 160f, proteinPer100g = 7f, carbsPer100g = 22f, fatPer100g = 4.5f,
                fiberPer100g = 2.2f, sugarPer100g = 2.5f, sodiumMgPer100g = 260f,
                potassiumMgPer100g = 185f, calciumMgPer100g = 28f, ironMgPer100g = 1.3f, vitaminCMgPer100g = 3.0f,
                description = "Estimated nutrition for $trimmed"
            )
        }
    }
}
