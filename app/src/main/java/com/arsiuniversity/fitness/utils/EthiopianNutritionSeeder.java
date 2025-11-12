package com.arsiuniversity.fitness.utils;

import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Utility class for seeding Ethiopian nutrition items in the database
 */
public class EthiopianNutritionSeeder {

    /**
     * Creates a list of Ethiopian nutrition items
     * @param createdBy User ID of creator
     * @return List of Ethiopian nutrition items
     */
    public static List<FirebaseNutrition> getEthiopianNutritionList(String createdBy) {
        List<FirebaseNutrition> nutritionList = new ArrayList<>();
        
        // BREAKFAST ITEMS
        nutritionList.add(createGenfo(createdBy));
        nutritionList.add(createEnkulal(createdBy));
        nutritionList.add(createKinche(createdBy));
        nutritionList.add(createChechebsa(createdBy));
        
        // LUNCH ITEMS
        nutritionList.add(createDoro(createdBy));
        nutritionList.add(createShiroWot(createdBy));
        nutritionList.add(createTibs(createdBy));
        nutritionList.add(createKitfo(createdBy));
        
        // DINNER ITEMS
        nutritionList.add(createBeyaynet(createdBy));
        nutritionList.add(createAtkilt(createdBy));
        nutritionList.add(createMisirWot(createdBy));
        
        // SNACKS
        nutritionList.add(createKoloSnack(createdBy));
        nutritionList.add(createDabo(createdBy));
        nutritionList.add(createBokolt(createdBy));
        
        return nutritionList;
    }
    
    /**
     * Seeds the nutrition database with Ethiopian foods
     * @param firebaseHelper Firebase helper instance
     * @param listener Callback for seeding completion
     */
    public static void seedEthiopianNutrition(FirebaseHelper firebaseHelper, FirebaseHelper.OnActionListener listener) {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            listener.onFailure("User not authenticated");
            return;
        }
        
        String userId = currentUser.getUid();
        List<FirebaseNutrition> nutritionItems = getEthiopianNutritionList(userId);
        
        // Counter for tracking completion
        final int[] completedCount = {0};
        final boolean[] hasError = {false};
        
        for (FirebaseNutrition nutrition : nutritionItems) {
            firebaseHelper.addNutrition(nutrition, new FirebaseHelper.OnNutritionActionListener() {
                @Override
                public void onSuccess(FirebaseNutrition addedNutrition) {
                    completedCount[0]++;
                    if (completedCount[0] >= nutritionItems.size() && !hasError[0]) {
                        listener.onSuccess();
                    }
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (!hasError[0]) {
                        hasError[0] = true;
                        listener.onFailure(errorMessage);
                    }
                }
            });
        }
    }
    
    // BREAKFAST ITEMS
    
    private static FirebaseNutrition createGenfo(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Genfo (Ethiopian Porridge)",
            "A thick, hearty Ethiopian breakfast porridge made from barley flour, served with spiced clarified butter and berbere",
            "Breakfast",
            "Strength",
            350, 12, 58, 8,
            "Barley flour, water, berbere, niter kibbeh (Ethiopian clarified butter)",
            "1. Boil water with salt\n2. Gradually whisk in barley flour until thick\n3. Cook on low heat for 10-15 minutes\n4. Serve with a well in the center filled with niter kibbeh and berbere",
            "High in complex carbohydrates for sustained energy, provides fiber for digestive health, and protein for muscle recovery. Contains essential minerals like iron and B vitamins.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createEnkulal(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Enkulal Firfir (Ethiopian Scrambled Eggs)",
            "Spiced scrambled eggs with tomatoes, onions, and jalapeños, often eaten with injera bread",
            "Breakfast",
            "Strength",
            280, 18, 12, 19,
            "Eggs, tomatoes, onions, jalapeño peppers, berbere, oil, salt",
            "1. Sauté onions until translucent\n2. Add diced tomatoes and jalapeños, cook until soft\n3. Season with berbere and salt\n4. Pour in beaten eggs and scramble\n5. Serve with injera bread",
            "Excellent source of complete protein, rich in choline for brain health, and provides antioxidants from vegetables. The spices boost metabolism and have anti-inflammatory properties.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createKinche(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Kinche (Cracked Wheat Porridge)",
            "A simple but nutritious Ethiopian breakfast made from cracked wheat, similar to bulgur but cooked as a porridge",
            "Breakfast",
            "Heart",
            240, 8, 46, 5,
            "Cracked wheat, water, salt, niter kibbeh (Ethiopian spiced butter)",
            "1. Rinse cracked wheat thoroughly\n2. Cook in salted water until tender (about 20 minutes)\n3. Drain any excess water\n4. Stir in niter kibbeh\n5. Season with salt to taste",
            "Whole grain breakfast that provides sustained energy, dietary fiber for heart health, and B vitamins. The low glycemic index helps control blood sugar levels.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createChechebsa(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Chechebsa (Kita Firfir)",
            "Shredded flatbread mixed with spiced butter and berbere, a popular Ethiopian breakfast",
            "Breakfast",
            "Obesity",
            320, 8, 45, 14,
            "Wheat flour, water, berbere, niter kibbeh, salt",
            "1. Make a thin flatbread from flour, water and salt\n2. Cook on a hot griddle until golden\n3. Break into small pieces\n4. Mix with melted niter kibbeh and berbere spice\n5. Serve warm",
            "Contains complex carbohydrates for energy. The spices in berbere have thermogenic properties that can boost metabolism, while the moderate portion size helps with weight management.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    // LUNCH ITEMS
    
    private static FirebaseNutrition createDoro(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Doro Wat (Spicy Chicken Stew)",
            "Ethiopia's national dish, a spicy and rich chicken stew made with berbere spice and served with injera",
            "Lunch",
            "Strength",
            420, 35, 22, 18,
            "Chicken, onions, berbere, garlic, ginger, clarified butter, hard-boiled eggs",
            "1. Sauté onions until caramelized (30-40 mins)\n2. Add berbere, garlic, and ginger\n3. Add chicken pieces and brown slightly\n4. Pour in water or broth and simmer for 45 minutes\n5. Add hard-boiled eggs and simmer another 15 minutes\n6. Serve with injera",
            "High in lean protein for muscle building and repair. The slow cooking process makes nutrients more accessible, while berbere provides antioxidants and anti-inflammatory compounds.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createShiroWot(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Shiro Wat (Legume Stew)",
            "A thick, pureed legume stew made from ground chickpeas or peas, popular during fasting periods",
            "Lunch",
            "Heart",
            310, 18, 40, 8,
            "Shiro powder (ground chickpeas or peas), onions, garlic, tomato, berbere, oil",
            "1. Sauté finely chopped onions and garlic\n2. Add berbere and tomato, cook for 5 minutes\n3. Mix shiro powder with water separately\n4. Slowly add the shiro mixture to the pot\n5. Simmer, stirring often to prevent burning\n6. Serve with injera",
            "Plant-based protein source that's low in fat and high in fiber. Excellent for heart health, weight management, and lowering cholesterol. Contains folate, iron, and magnesium.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createTibs(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Key Wat (Beef Tibs)",
            "Ethiopian beef sautéed with onions, peppers, and aromatic spices",
            "Lunch",
            "Strength",
            380, 32, 12, 22,
            "Beef, onions, tomatoes, jalapeño peppers, rosemary, garlic, niter kibbeh",
            "1. Heat pan until very hot\n2. Sauté beef cubes with niter kibbeh until browned\n3. Add onions, tomatoes, and jalapeños\n4. Season with rosemary, garlic and other spices\n5. Cook until vegetables are tender but still crisp\n6. Serve hot with injera",
            "Excellent source of high-quality protein and iron for muscle development and preventing anemia. Contains vitamin B12 for energy production and nervous system health.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createKitfo(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Kitfo (Ethiopian Steak Tartare)",
            "Minced raw or rare beef seasoned with mitmita (spice blend) and niter kibbeh",
            "Lunch",
            "Strength",
            390, 38, 2, 24,
            "Fresh lean beef, mitmita spice, niter kibbeh, kocho (false banana bread) or injera",
            "1. Mince very fresh beef finely\n2. Warm niter kibbeh\n3. Mix warm niter kibbeh with mitmita spice\n4. Combine with the minced beef\n5. Serve immediately, traditionally with kocho or injera",
            "Very high in protein and essential amino acids for muscle building. Rich in iron, zinc, and vitamin B12. Important to use extremely fresh beef from a trusted source.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    // DINNER ITEMS
    
    private static FirebaseNutrition createBeyaynet(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Beyaynet (Vegetarian Combination)",
            "A colorful assortment of vegetarian dishes served on injera, popular during fasting days",
            "Dinner",
            "Heart",
            450, 18, 65, 15,
            "Misir wat (lentil stew), kik alicha (yellow split pea stew), gomen (collard greens), atakilt wat (cabbage and carrots), injera",
            "1. Prepare each component separately\n2. Arrange on a large piece of injera\n3. Traditionally eaten by tearing pieces of injera and using it to scoop up the various dishes",
            "This balanced vegetarian meal provides a complete protein when lentils and grains are combined. Rich in fiber, vitamins, and minerals. The variety of vegetables delivers diverse antioxidants and phytonutrients.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createAtkilt(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Atakilt Wat (Cabbage and Potato Stew)",
            "A mild Ethiopian vegetable stew with cabbage, carrots, potatoes, and turmeric",
            "Dinner",
            "Obesity",
            220, 5, 40, 6,
            "Cabbage, carrots, potatoes, onions, garlic, turmeric, oil",
            "1. Sauté onions and garlic\n2. Add turmeric and other spices\n3. Add potatoes and cook for 5 minutes\n4. Add carrots and cabbage\n5. Cook until vegetables are tender but not mushy\n6. Serve with injera",
            "Low in calories but high in fiber, helping with satiety and weight management. Rich in vitamin C, vitamin K, and antioxidants. The turmeric provides anti-inflammatory benefits.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createMisirWot(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Misir Wat (Spiced Red Lentil Stew)",
            "A spicy Ethiopian red lentil stew flavored with berbere",
            "Dinner",
            "Heart",
            280, 18, 42, 4,
            "Red lentils, onions, garlic, berbere, oil",
            "1. Sauté onions until golden\n2. Add garlic and berbere\n3. Add washed red lentils\n4. Pour in water or vegetable broth\n5. Simmer until lentils are fully cooked and soft\n6. Serve with injera",
            "Excellent plant-based protein source with low fat content. High in soluble fiber which helps lower cholesterol. Rich in folate and iron. Lentils have a low glycemic index, beneficial for blood sugar control.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    // SNACKS
    
    private static FirebaseNutrition createKoloSnack(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Kolo (Roasted Barley Snack)",
            "A popular Ethiopian snack made of roasted barley, sometimes mixed with peanuts and spices",
            "Snack",
            "Yoga",
            180, 6, 30, 4,
            "Barley, peanuts, sunflower seeds, chickpeas (optional), salt, berbere (optional)",
            "1. Clean barley grains\n2. Roast barley in a dry pan until lightly browned\n3. Add peanuts and seeds in the last few minutes of roasting\n4. Season with salt and berbere if desired\n5. Cool before storing in an airtight container",
            "A portable, energy-dense snack rich in complex carbohydrates. Provides sustained energy for physical activities. Contains fiber and some protein, making it a balanced snack option.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createDabo(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Dabo (Ethiopian Homemade Bread)",
            "A traditional Ethiopian slightly sweet bread, often flavored with spices",
            "Snack",
            "Yoga",
            220, 6, 42, 3,
            "Wheat flour, water, sugar, oil, yeast, salt, optional spices (coriander, cardamom)",
            "1. Mix flour, yeast, sugar, and salt\n2. Add water and oil to form a dough\n3. Knead until smooth\n4. Let rise for 1 hour\n5. Bake in a preheated oven until golden\n6. Cool before slicing",
            "Provides complex carbohydrates for sustained energy. The fermentation process makes nutrients more bioavailable. Can be enriched with whole grains for added fiber and nutrients.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
    
    private static FirebaseNutrition createBokolt(String createdBy) {
        FirebaseNutrition nutrition = new FirebaseNutrition(
            "Bokolt (Boiled Corn on the Cob)",
            "Fresh corn on the cob boiled and seasoned with salt, a common Ethiopian street food",
            "Snack",
            "Obesity",
            120, 4, 25, 1,
            "Fresh corn on the cob, water, salt",
            "1. Remove husks and silk from corn\n2. Boil water with a pinch of salt\n3. Add corn and boil for 5-8 minutes until tender\n4. Drain and serve, optionally seasoned with salt",
            "Low in calories yet filling due to fiber content. Contains antioxidants like lutein and zeaxanthin that benefit eye health. Provides vitamins and minerals including vitamin C, B vitamins, and potassium.",
            createdBy
        );
        nutrition.setCreatedAt(new Date());
        nutrition.setUpdatedAt(new Date());
        return nutrition;
    }
} 