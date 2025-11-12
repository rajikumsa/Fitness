package com.arsiuniversity.fitness.utils;

import android.app.AlertDialog;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.arsiuniversity.fitness.model.CompletedExercise;
import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.model.UserStatistics;
import com.arsiuniversity.fitness.model.WorkoutPlan;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.arsiuniversity.fitness.model.WorkoutSession;
import com.arsiuniversity.fitness.model.Rating;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;

// Firebase Storage imports commented out temporarily
// import com.google.firebase.storage.FirebaseStorage;
// import com.google.firebase.storage.StorageReference;

/**
 * Helper class for Firebase operations
 */
public class FirebaseHelper {
    private static final String TAG = "FirebaseHelper";
    
    // Firebase instances
    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mFirestore;
    // Firebase Storage will be initialized after the dependency is added
    // private final FirebaseStorage mStorage;
    
    // Collection references
    private final CollectionReference usersCollection;
    private final CollectionReference workoutsCollection;
    private final CollectionReference nutritionCollection;
    private final CollectionReference statisticsCollection;
    private final CollectionReference exercisesCollection;
    private final CollectionReference categoriesCollection;
    private final CollectionReference completedExercisesCollection;
    private final CollectionReference sessionCollection;
    private final CollectionReference workoutPlansCollection;
    private final CollectionReference ratingsCollection;
    private final CollectionReference thirtyDayWorkoutPlansCollection;
    
    // Instance variables for assigned users
    private String assignedUserId;
    private String assignedUserName;
    
    // Singleton instance
    private static FirebaseHelper instance;
    
    // Private constructor to prevent instantiation
    private FirebaseHelper() {
        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
        // mStorage = FirebaseStorage.getInstance();
        
        // Initialize collection references
        usersCollection = mFirestore.collection("users");
        workoutsCollection = mFirestore.collection("workouts");
        nutritionCollection = mFirestore.collection("nutrition");
        statisticsCollection = mFirestore.collection("statistics");
        exercisesCollection = mFirestore.collection("exercises");
        categoriesCollection = mFirestore.collection("categories");
        completedExercisesCollection = mFirestore.collection("completedExercises");
        sessionCollection = mFirestore.collection("workoutSessions");
        workoutPlansCollection = mFirestore.collection("workoutPlans");
        ratingsCollection = mFirestore.collection("ratings");
        thirtyDayWorkoutPlansCollection = mFirestore.collection("thirtyDayWorkoutPlans");
    }
    
    /**
     * Get the singleton instance of FirebaseHelper
     */
    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }
    
    /**
     * Get current authenticated user
     */
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }
    
    /**
     * Check if user is authenticated
     */
    public boolean isUserAuthenticated() {
        return mAuth.getCurrentUser() != null;
    }
    
    /**
     * Register a new user with email and password
     */
    public void registerUser(String email, String password, String fullName, int age, 
                          final OnUserRegistrationListener listener) {
        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    FirebaseUser firebaseUser = task.getResult().getUser();
                    if (firebaseUser != null) {
                        // Create user document in Firestore
                        User user = new User(
                            firebaseUser.getUid(),
                            fullName,
                            email,
                            age,
                            "user", // Default role
                            true // Active by default
                        );
                        
                        // Note: Email verification is now handled in the RegistrationActivity
                        // for better user feedback and dialog display
                        saveUserToFirestore(user, listener);
                    } else {
                        listener.onFailure("User registration failed");
                    }
                } else {
                    listener.onFailure(task.getException() != null ? 
                        task.getException().getMessage() : "Registration failed");
                }
            });
    }
    
    /**
     * Save user data to Firestore
     */
    private void saveUserToFirestore(User user, final OnUserRegistrationListener listener) {
        usersCollection.document(user.getUserId())
            .set(user)
            .addOnSuccessListener(aVoid -> listener.onSuccess(user))
            .addOnFailureListener(e -> {
                // If saving to Firestore fails, delete the Auth user
                if (getCurrentUser() != null) {
                    getCurrentUser().delete();
                }
                listener.onFailure(e.getMessage());
            });
    }
    
    /**
     * Log in a user with email and password
     */
    public void loginUser(String email, String password, final OnLoginListener listener) {
        mAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    // Get user details from Firestore
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                    if (firebaseUser != null) {
                        getUserData(firebaseUser.getUid(), listener);
                    } else {
                        listener.onFailure("Login failed");
                    }
                } else {
                    listener.onFailure(task.getException() != null ? 
                        task.getException().getMessage() : "Login failed");
                }
            });
    }
    
    /**
     * Get user data from Firestore
     */
    public void getUserData(String userId, final OnLoginListener listener) {
        usersCollection.document(userId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    User user = documentSnapshot.toObject(User.class);
                    listener.onSuccess(user);
                } else {
                    listener.onFailure("User data not found");
                }
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Log out the current user
     */
    public void logoutUser() {
        mAuth.signOut();
    }
    
    /**
     * Get all users (admin function)
     */
    public void getAllUsers(final OnUsersLoadedListener listener) {
        usersCollection.get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<User> userList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    User user = document.toObject(User.class);
                    userList.add(user);
                }
                listener.onUsersLoaded(userList);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Check if there are any admin users in the system
     */
    public void checkForAdminUsers(final OnAdminCheckListener listener) {
        usersCollection.whereEqualTo("role", "admin").limit(1).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                boolean hasAdmin = !queryDocumentSnapshots.isEmpty();
                listener.onAdminCheckComplete(hasAdmin);
            })
            .addOnFailureListener(e -> listener.onAdminCheckFailed(e.getMessage()));
    }
    
    /**
     * Add a new user (admin function)
     */
    public void addUser(User user, final OnUserActionListener listener) {
        usersCollection.document(user.getUserId())
            .set(user)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update user data (admin function)
     */
    public void updateUser(User user, final OnUserActionListener listener) {
        usersCollection.document(user.getUserId())
            .set(user)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete a user (admin function)
     */
    public void deleteUser(String userId, final OnUserActionListener listener) {
        usersCollection.document(userId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update user profile
     */
    public void updateUserProfile(String userId, String fullName, String email, 
                               final OnUserActionListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("email", email);
        
        usersCollection.document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Change user password
     */
    public void changePassword(String newPassword, final OnUserActionListener listener) {
        FirebaseUser user = getCurrentUser();
        if (user != null) {
            user.updatePassword(newPassword)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
        } else {
            listener.onFailure("User not authenticated");
        }
    }
    
    /**
     * Get user statistics (admin function)
     */
    public void getUserStats(final OnStatsLoadedListener listener) {
        usersCollection.get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                int totalUsers = queryDocumentSnapshots.size();
                int activeUsers = 0;
                
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    User user = document.toObject(User.class);
                    if (user.isActive()) {
                        activeUsers++;
                    }
                }
                
                listener.onStatsLoaded(totalUsers, activeUsers);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    // =========================== EXERCISE MANAGEMENT ===========================
    
    /**
     * Add a new exercise category
     */
    public void addCategory(FirebaseCategory category, final OnCategoryActionListener listener) {
        categoriesCollection.add(category)
            .addOnSuccessListener(documentReference -> {
                String categoryId = documentReference.getId();
                category.setCategoryId(categoryId);
                
                // Update document with ID
                categoriesCollection.document(categoryId)
                    .set(category)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(category))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update an exercise category
     */
    public void updateCategory(FirebaseCategory category, final OnCategoryActionListener listener) {
        category.updateTimestamp();
        categoriesCollection.document(category.getCategoryId())
            .set(category)
            .addOnSuccessListener(aVoid -> listener.onSuccess(category))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete an exercise category
     */
    public void deleteCategory(String categoryId, final OnActionListener listener) {
        // First check if there are exercises in this category
        exercisesCollection.whereEqualTo("categoryId", categoryId).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (queryDocumentSnapshots.isEmpty()) {
                    // No exercises in this category, safe to delete
                    categoriesCollection.document(categoryId)
                        .delete()
                        .addOnSuccessListener(aVoid -> listener.onSuccess())
                        .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
                } else {
                    // Category has exercises, can't delete
                    listener.onFailure("Cannot delete category with existing exercises");
                }
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all exercise categories
     */
    public void getAllCategories(final OnCategoriesLoadedListener listener) {
        categoriesCollection.orderBy("name").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseCategory> categories = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseCategory category = document.toObject(FirebaseCategory.class);
                    categories.add(category);
                }
                listener.onCategoriesLoaded(categories);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all exercise categories (alias for getAllCategories)
     */
    public void getExerciseCategories(final OnCategoriesLoadedListener listener) {
        getAllCategories(listener);
    }
    
    /**
     * Add a new exercise
     */
    public void addExercise(FirebaseExercise exercise, final OnExerciseActionListener listener) {
        exercisesCollection.add(exercise)
            .addOnSuccessListener(documentReference -> {
                String exerciseId = documentReference.getId();
                exercise.setExerciseId(exerciseId);
                
                // Update document with ID
                exercisesCollection.document(exerciseId)
                    .set(exercise)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(exercise))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update an exercise
     */
    public void updateExercise(FirebaseExercise exercise, final OnExerciseActionListener listener) {
        exercise.updateTimestamp();
        exercisesCollection.document(exercise.getExerciseId())
            .set(exercise)
            .addOnSuccessListener(aVoid -> listener.onSuccess(exercise))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete an exercise
     */
    public void deleteExercise(String exerciseId, final OnActionListener listener) {
        exercisesCollection.document(exerciseId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all exercises
     */
    public void getAllExercises(final OnExercisesLoadedListener listener) {
        exercisesCollection.orderBy("name").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseExercise> exercises = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseExercise exercise = document.toObject(FirebaseExercise.class);
                    exercises.add(exercise);
                }
                listener.onExercisesLoaded(exercises);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get exercises by category
     */
    public void getExercisesByCategory(String categoryId, final OnExercisesLoadedListener listener) {
        exercisesCollection.whereEqualTo("categoryId", categoryId)
            .orderBy("name")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseExercise> exercises = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseExercise exercise = document.toObject(FirebaseExercise.class);
                    exercises.add(exercise);
                }
                listener.onExercisesLoaded(exercises);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    // =========================== NUTRITION MANAGEMENT ===========================
    
    /**
     * Add a new nutrition item
     */
    public void addNutrition(FirebaseNutrition nutrition, final OnNutritionActionListener listener) {
        nutritionCollection.add(nutrition)
            .addOnSuccessListener(documentReference -> {
                String nutritionId = documentReference.getId();
                nutrition.setNutritionId(nutritionId);
                
                // Update document with ID
                nutritionCollection.document(nutritionId)
                    .set(nutrition)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(nutrition))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update a nutrition item
     */
    public void updateNutrition(FirebaseNutrition nutrition, final OnNutritionActionListener listener) {
        nutrition.updateTimestamp();
        nutritionCollection.document(nutrition.getNutritionId())
            .set(nutrition)
            .addOnSuccessListener(aVoid -> listener.onSuccess(nutrition))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete a nutrition item
     */
    public void deleteNutrition(String nutritionId, final OnActionListener listener) {
        nutritionCollection.document(nutritionId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all nutrition items
     */
    public void getAllNutrition(final OnNutritionListLoadedListener listener) {
        nutritionCollection.orderBy("name").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseNutrition> nutritionList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseNutrition nutrition = document.toObject(FirebaseNutrition.class);
                    nutritionList.add(nutrition);
                }
                listener.onNutritionListLoaded(nutritionList);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get nutrition items by category
     */
    public void getNutritionByCategory(String category, final OnNutritionListLoadedListener listener) {
        nutritionCollection.whereEqualTo("category", category)
            .orderBy("name")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseNutrition> nutritionList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseNutrition nutrition = document.toObject(FirebaseNutrition.class);
                    nutritionList.add(nutrition);
                }
                listener.onNutritionListLoaded(nutritionList);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get nutrition items by exercise category
     */
    public void getNutritionByExerciseCategory(String exerciseCategory, final OnNutritionListLoadedListener listener) {
        nutritionCollection.whereEqualTo("exerciseCategory", exerciseCategory)
            .orderBy("name")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseNutrition> nutritionList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseNutrition nutrition = document.toObject(FirebaseNutrition.class);
                    nutritionList.add(nutrition);
                }
                listener.onNutritionListLoaded(nutritionList);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get nutrition items created by a specific nutritionist
     */
    public void getNutritionByNutritionist(String nutritionistId, final OnNutritionListLoadedListener listener) {
        nutritionCollection.whereEqualTo("createdBy", nutritionistId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<FirebaseNutrition> nutritionList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    FirebaseNutrition nutrition = document.toObject(FirebaseNutrition.class);
                    nutritionList.add(nutrition);
                }
                listener.onNutritionListLoaded(nutritionList);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error getting nutritionist's nutrition items", e);
                listener.onFailure(e.getMessage());
            });
    }
    
    /**
     * Get total count of nutrition items
     */
    public void getTotalNutritionItemsCount(final OnCountListener listener) {
        nutritionCollection.get()
            .addOnSuccessListener(queryDocumentSnapshots -> 
                listener.onSuccess(queryDocumentSnapshots.size()))
            .addOnFailureListener(e -> 
                listener.onSuccess(0)); // Return 0 on failure
    }
    
    // =========================== USER STATISTICS MANAGEMENT ===========================
    
    /**
     * Add user statistics
     */
    public void addUserStatistics(UserStatistics statistics, final OnStatisticsActionListener listener) {
        statisticsCollection.add(statistics)
            .addOnSuccessListener(documentReference -> {
                String statisticId = documentReference.getId();
                statistics.setStatisticId(statisticId);
                
                // Update document with ID
                statisticsCollection.document(statisticId)
                    .set(statistics)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(statistics))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update user statistics
     */
    public void updateUserStatistics(UserStatistics statistics, final OnStatisticsActionListener listener) {
        statisticsCollection.document(statistics.getStatisticId())
            .set(statistics)
            .addOnSuccessListener(aVoid -> listener.onSuccess(statistics))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete user statistics
     */
    public void deleteUserStatistics(String statisticId, final OnActionListener listener) {
        statisticsCollection.document(statisticId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get user statistics by user ID
     */
    public void getUserStatistics(String userId, final OnStatisticsListLoadedListener listener) {
        statisticsCollection.whereEqualTo("userId", userId)
            .orderBy("date", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<UserStatistics> statisticsList = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    UserStatistics statistics = document.toObject(UserStatistics.class);
                    statisticsList.add(statistics);
                }
                listener.onStatisticsListLoaded(statisticsList);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get latest user statistics by user ID
     */
    public void getLatestUserStatistics(String userId, final OnStatisticsActionListener listener) {
        statisticsCollection.whereEqualTo("userId", userId)
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    UserStatistics statistics = queryDocumentSnapshots.getDocuments()
                        .get(0).toObject(UserStatistics.class);
                    listener.onSuccess(statistics);
                } else {
                    listener.onFailure("No statistics found for user");
                }
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    // =========================== COMPLETED EXERCISE MANAGEMENT ===========================
    
    /**
     * Add completed exercise to Firestore
     */
    public void addCompletedExercise(CompletedExercise exercise, final OnCompletedExerciseListener listener) {
        completedExercisesCollection.add(exercise)
            .addOnSuccessListener(documentReference -> {
                String id = documentReference.getId();
                exercise.setId(id);
                
                // Update document with ID
                completedExercisesCollection.document(id)
                    .set(exercise)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(exercise))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Remove completed exercise from Firestore
     */
    public void removeCompletedExercise(String exerciseId, final OnActionListener listener) {
        completedExercisesCollection.document(exerciseId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all completed exercises for a user
     */
    public void getUserCompletedExercises(String userId, final OnCompletedExercisesLoadedListener listener) {
        completedExercisesCollection
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<CompletedExercise> exercises = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    CompletedExercise exercise = document.toObject(CompletedExercise.class);
                    exercises.add(exercise);
                }
                listener.onCompletedExercisesLoaded(exercises);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Check if the user has already completed this exercise today
     */
    public void checkExerciseCompletedToday(String userId, String exerciseName, 
                                          final OnExerciseCompletedCheckListener listener) {
        // Get all completed exercises for the user first
        getUserCompletedExercises(userId, new OnCompletedExercisesLoadedListener() {
            @Override
            public void onCompletedExercisesLoaded(List<CompletedExercise> exercises) {
                // Get the date range for today
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                Date startOfDay = calendar.getTime();
                
                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                calendar.set(Calendar.MILLISECOND, 999);
                Date endOfDay = calendar.getTime();
                
                // Filter the exercises locally
                CompletedExercise foundExercise = null;
                for (CompletedExercise exercise : exercises) {
                    // Check if this is the exercise we're looking for and it was completed today
                    if (exercise.getExerciseName().equals(exerciseName)) {
                        Date completedDate = exercise.getCompletedDate();
                        if (completedDate != null && 
                            completedDate.compareTo(startOfDay) >= 0 && 
                            completedDate.compareTo(endOfDay) <= 0) {
                            foundExercise = exercise;
                            break;
                        }
                    }
                }
                
                // Return the result
                listener.onCheckComplete(foundExercise != null, foundExercise);
            }
            
            @Override
            public void onFailure(String errorMessage) {
                listener.onCheckFailed(errorMessage);
            }
        });
    }
    
    // =========================== WORKOUT SESSION MANAGEMENT ===========================
    
    /**
     * Start a new workout session
     */
    public void startWorkoutSession(String userId, String workoutType, final OnSessionActionListener listener) {
        Log.d("FirebaseHelper", "startWorkoutSession: Creating new session for user: " + userId + ", type: " + workoutType);
        
        if (userId == null || userId.isEmpty()) {
            Log.e("FirebaseHelper", "startWorkoutSession: Invalid user ID");
            listener.onFailure("Invalid user ID");
            return;
        }
        
        if (workoutType == null || workoutType.isEmpty()) {
            Log.e("FirebaseHelper", "startWorkoutSession: Invalid workout type");
            listener.onFailure("Invalid workout type");
            return;
        }
        
        WorkoutSession session = new WorkoutSession(userId, workoutType);
        
        sessionCollection.add(session)
            .addOnSuccessListener(documentReference -> {
                String sessionId = documentReference.getId();
                session.setSessionId(sessionId);
                
                Log.d("FirebaseHelper", "startWorkoutSession: Created session with ID: " + sessionId);
                
                // Update the document with its ID
                documentReference.update("sessionId", sessionId)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("FirebaseHelper", "startWorkoutSession: Updated session with ID");
                        listener.onSuccess(session);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("FirebaseHelper", "startWorkoutSession: Failed to update session ID: " + e.getMessage());
                        listener.onFailure(e.getMessage());
                    });
            })
            .addOnFailureListener(e -> {
                Log.e("FirebaseHelper", "startWorkoutSession: Failed to create session: " + e.getMessage());
                listener.onFailure(e.getMessage());
            });
    }
    
    /**
     * End a workout session
     */
    public void endWorkoutSession(WorkoutSession session, final OnSessionActionListener listener) {
        if (session == null || session.getSessionId() == null) {
            listener.onFailure("Invalid session");
            return;
        }
        
        // Set end time and calculate duration
        session.endSession();
        
        sessionCollection.document(session.getSessionId())
            .set(session)
            .addOnSuccessListener(aVoid -> listener.onSuccess(session))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update a workout session in Firestore
     */
    public void updateWorkoutSession(WorkoutSession session, final OnSessionActionListener listener) {
        if (session == null || session.getSessionId() == null) {
            if (listener != null) {
                listener.onFailure("Invalid session data");
            }
            return;
        }

        sessionCollection.document(session.getSessionId())
            .set(session)
            .addOnSuccessListener(aVoid -> {
                if (listener != null) {
                    listener.onSuccess(session);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Delete a workout session
     */
    public void deleteWorkoutSession(String sessionId, final OnActionListener listener) {
        if (sessionId == null || sessionId.isEmpty()) {
            listener.onFailure("Invalid session ID");
            return;
        }
        
        sessionCollection.document(sessionId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get a specific workout session by ID
     */
    public void getWorkoutSession(String sessionId, final OnSessionActionListener listener) {
        sessionCollection.document(sessionId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    WorkoutSession session = documentSnapshot.toObject(WorkoutSession.class);
                    listener.onSuccess(session);
                } else {
                    listener.onFailure("Session not found");
                }
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get user's current active session
     */
    public void getCurrentSession(String userId, final OnSessionActionListener listener) {
        Log.d("FirebaseHelper", "getCurrentSession: Searching for active session for user: " + userId);
        
        if (userId == null || userId.isEmpty()) {
            Log.e("FirebaseHelper", "getCurrentSession: Invalid user ID");
            listener.onFailure("Invalid user ID");
            return;
        }
        
        sessionCollection.whereEqualTo("userId", userId)
            .whereEqualTo("endTime", null)  // Only get sessions that haven't ended
            .orderBy("startTime", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                Log.d("FirebaseHelper", "getCurrentSession: Query returned " + queryDocumentSnapshots.size() + " documents");
                
                if (!queryDocumentSnapshots.isEmpty()) {
                    WorkoutSession session = queryDocumentSnapshots.getDocuments()
                        .get(0).toObject(WorkoutSession.class);
                    
                    if (session != null) {
                        Log.d("FirebaseHelper", "getCurrentSession: Found active session with ID: " + session.getSessionId());
                        listener.onSuccess(session);
                    } else {
                        Log.e("FirebaseHelper", "getCurrentSession: Failed to parse session document");
                        listener.onFailure("Failed to parse session document");
                    }
                } else {
                    Log.d("FirebaseHelper", "getCurrentSession: No active session found for user: " + userId);
                    listener.onFailure("No active session found");
                }
            })
            .addOnFailureListener(e -> {
                Log.e("FirebaseHelper", "getCurrentSession: Error querying for active session: " + e.getMessage());
                listener.onFailure(e.getMessage());
            });
    }

    /**
     * Get user's workout sessions
     */
    public void getUserWorkoutSessions(String userId, final OnSessionsLoadedListener listener) {
        Log.d("FirebaseHelper", "getUserWorkoutSessions: Loading sessions for user: " + userId);
        
        if (userId == null || userId.isEmpty()) {
            Log.e("FirebaseHelper", "getUserWorkoutSessions: Invalid user ID");
            listener.onFailure("Invalid user ID");
            return;
        }
        
        sessionCollection.whereEqualTo("userId", userId)
            .orderBy("startTime", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                Log.d("FirebaseHelper", "getUserWorkoutSessions: Query returned " + queryDocumentSnapshots.size() + " documents");
                
                List<WorkoutSession> sessions = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    try {
                    WorkoutSession session = document.toObject(WorkoutSession.class);
                    sessions.add(session);
                        Log.d("FirebaseHelper", "getUserWorkoutSessions: Added session ID: " + session.getSessionId());
                    } catch (Exception e) {
                        Log.e("FirebaseHelper", "getUserWorkoutSessions: Error parsing session: " + e.getMessage());
                }
                }
                
                Log.d("FirebaseHelper", "getUserWorkoutSessions: Returning " + sessions.size() + " sessions");
                listener.onSessionsLoaded(sessions);
            })
            .addOnFailureListener(e -> {
                Log.e("FirebaseHelper", "getUserWorkoutSessions: Error querying sessions: " + e.getMessage());
                listener.onFailure(e.getMessage());
            });
    }
    
    /**
     * Get user's session statistics
     */
    public void getUserSessionStats(String userId, final OnSessionStatsListener listener) {
        sessionCollection.whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                int totalSessions = queryDocumentSnapshots.size();
                int totalMinutes = 0;
                int totalCalories = 0;
                
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    WorkoutSession session = document.toObject(WorkoutSession.class);
                    totalMinutes += session.getDurationMinutes();
                    totalCalories += session.getCaloriesBurned();
                }
                
                listener.onStatsLoaded(totalSessions, totalMinutes, totalCalories);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    // =========================== WORKOUT PLAN MANAGEMENT ===========================
    
    /**
     * Add a new workout plan
     */
    public void addWorkoutPlan(WorkoutPlan plan, final OnWorkoutPlanActionListener listener) {
        // Generate a document ID
        DocumentReference planRef = workoutPlansCollection.document();
        plan.setPlanId(planRef.getId());
        
        // Save the plan
        planRef.set(plan)
            .addOnSuccessListener(aVoid -> {
                if (listener != null) {
                    listener.onSuccess(plan);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Update an existing workout plan
     */
    public void updateWorkoutPlan(WorkoutPlan plan, final OnWorkoutPlanActionListener listener) {
        plan.updateTimestamp();
        workoutPlansCollection.document(plan.getPlanId())
            .set(plan)
            .addOnSuccessListener(aVoid -> {
                if (listener != null) {
                    listener.onSuccess(plan);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Delete a workout plan
     */
    public void deleteWorkoutPlan(String planId, final OnActionListener listener) {
        workoutPlansCollection.document(planId)
            .delete()
            .addOnSuccessListener(aVoid -> {
                if (listener != null) {
                    listener.onSuccess();
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Get all workout plans
     */
    public void getAllWorkoutPlans(final OnWorkoutPlansLoadedListener listener) {
        workoutPlansCollection
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<WorkoutPlan> plans = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    WorkoutPlan plan = document.toObject(WorkoutPlan.class);
                    plans.add(plan);
                }
                if (listener != null) {
                    listener.onWorkoutPlansLoaded(plans);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Get workout plans created by a specific trainer
     */
    public void getTrainerWorkoutPlans(String trainerId, final OnWorkoutPlansLoadedListener listener) {
        workoutPlansCollection
            .whereEqualTo("createdBy", trainerId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<WorkoutPlan> plans = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    WorkoutPlan plan = document.toObject(WorkoutPlan.class);
                    plans.add(plan);
                }
                if (listener != null) {
                    listener.onWorkoutPlansLoaded(plans);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Get public workout plans
     */
    public void getPublicWorkoutPlans(final OnWorkoutPlansLoadedListener listener) {
        workoutPlansCollection
            .whereEqualTo("public", true)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<WorkoutPlan> plans = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    WorkoutPlan plan = document.toObject(WorkoutPlan.class);
                    plans.add(plan);
                }
                if (listener != null) {
                    listener.onWorkoutPlansLoaded(plans);
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Get a specific workout plan by ID
     */
    public void getWorkoutPlan(String planId, final OnWorkoutPlanActionListener listener) {
        workoutPlansCollection.document(planId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    WorkoutPlan plan = documentSnapshot.toObject(WorkoutPlan.class);
                    if (listener != null) {
                        listener.onSuccess(plan);
                    }
                } else {
                    if (listener != null) {
                        listener.onFailure("Workout plan not found");
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (listener != null) {
                    listener.onFailure(e.getMessage());
                }
            });
    }
    
    /**
     * Start a workout session from a workout plan
     */
    public void startWorkoutSessionFromPlan(String userId, String planId, final OnSessionActionListener listener) {
        Log.d("FirebaseHelper", "startWorkoutSessionFromPlan: Starting session from plan ID: " + planId + " for user: " + userId);
        
        if (userId == null || userId.isEmpty()) {
            Log.e("FirebaseHelper", "startWorkoutSessionFromPlan: Invalid user ID");
            if (listener != null) {
                listener.onFailure("Invalid user ID");
            }
            return;
        }
        
        if (planId == null || planId.isEmpty()) {
            Log.e("FirebaseHelper", "startWorkoutSessionFromPlan: Invalid plan ID");
            if (listener != null) {
                listener.onFailure("Invalid plan ID");
            }
            return;
        }
        
        // First get the workout plan
        getWorkoutPlan(planId, new OnWorkoutPlanActionListener() {
            @Override
            public void onSuccess(WorkoutPlan plan) {
                Log.d("FirebaseHelper", "startWorkoutSessionFromPlan: Got workout plan: " + plan.getName());
                
                // Create a new workout session from the plan
                WorkoutSession session = new WorkoutSession(userId, plan.getCategory());
                session.setExercises(new HashMap<>(plan.getExerciseDetails()));
                
                Log.d("FirebaseHelper", "startWorkoutSessionFromPlan: Created session object with type: " + session.getWorkoutType());
                
                // Save the session
                DocumentReference sessionRef = sessionCollection.document();
                session.setSessionId(sessionRef.getId());
                
                Log.d("FirebaseHelper", "startWorkoutSessionFromPlan: Saving session with ID: " + session.getSessionId());
                
                sessionRef.set(session)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("FirebaseHelper", "startWorkoutSessionFromPlan: Session saved successfully");
                        if (listener != null) {
                            listener.onSuccess(session);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("FirebaseHelper", "startWorkoutSessionFromPlan: Failed to save session: " + e.getMessage());
                        if (listener != null) {
                            listener.onFailure(e.getMessage());
                        }
                    });
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.e("FirebaseHelper", "startWorkoutSessionFromPlan: Failed to load workout plan: " + errorMessage);
                if (listener != null) {
                    listener.onFailure("Failed to load workout plan: " + errorMessage);
                }
            }
        });
    }
    
    // Listener interfaces
    
    public interface OnUserRegistrationListener {
        void onSuccess(User user);
        void onFailure(String errorMessage);
    }
    
    public interface OnLoginListener {
        void onSuccess(User user);
        void onFailure(String errorMessage);
    }
    
    public interface OnUsersLoadedListener {
        void onUsersLoaded(List<User> users);
        void onFailure(String errorMessage);
    }
    
    public interface OnUserActionListener {
        void onSuccess();
        void onFailure(String errorMessage);
    }
    
    public interface OnStatsLoadedListener {
        void onStatsLoaded(int totalUsers, int activeUsers);
        void onFailure(String errorMessage);
    }
    
    public interface OnAdminCheckListener {
        void onAdminCheckComplete(boolean hasAdmin);
        void onAdminCheckFailed(String errorMessage);
    }
    
    public interface OnActionListener {
        void onSuccess();
        void onFailure(String errorMessage);
    }
    
    public interface OnNutritionActionListener {
        void onSuccess(FirebaseNutrition nutrition);
        void onFailure(String errorMessage);
    }
    
    public interface OnNutritionListLoadedListener {
        void onNutritionListLoaded(List<FirebaseNutrition> nutritionList);
        void onFailure(String errorMessage);
    }
    
    public interface OnStatisticsActionListener {
        void onSuccess(UserStatistics statistics);
        void onFailure(String errorMessage);
    }
    
    public interface OnStatisticsListLoadedListener {
        void onStatisticsListLoaded(List<UserStatistics> statisticsList);
        void onFailure(String errorMessage);
    }
    
    public interface OnCategoryActionListener {
        void onSuccess(FirebaseCategory category);
        void onFailure(String errorMessage);
    }
    
    public interface OnCategoriesLoadedListener {
        void onCategoriesLoaded(List<FirebaseCategory> categories);
        void onFailure(String errorMessage);
    }
    
    public interface OnExerciseActionListener {
        void onSuccess(FirebaseExercise exercise);
        void onFailure(String errorMessage);
    }
    
    public interface OnExercisesLoadedListener {
        void onExercisesLoaded(List<FirebaseExercise> exercises);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for completed exercise operations
     */
    public interface OnCompletedExerciseListener {
        void onSuccess(CompletedExercise exercise);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for getting completed exercises
     */
    public interface OnCompletedExercisesLoadedListener {
        void onCompletedExercisesLoaded(List<CompletedExercise> exercises);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for checking if exercise was completed today
     */
    public interface OnExerciseCompletedCheckListener {
        void onCheckComplete(boolean completed, CompletedExercise exercise);
        void onCheckFailed(String errorMessage);
    }

    /**
     * Send verification email to the current user
     */
    public void sendEmailVerification(final OnActionListener listener) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUser.sendEmailVerification()
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
        } else {
            listener.onFailure("No user is signed in");
        }
    }

    /**
     * Send password reset email
     */
    public void sendPasswordResetEmail(String email, final OnActionListener listener) {
        mAuth.sendPasswordResetEmail(email)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    /**
     * Check if user's email is verified
     */
    public boolean isEmailVerified() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        return currentUser != null && currentUser.isEmailVerified();
    }

    /**
     * Reload current user to check for updated verification status
     */
    public void reloadUser(final OnActionListener listener) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            user.reload()
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
        } else {
            listener.onFailure("User not authenticated");
        }
    }

    /**
     * Listener for count operations
     */
    public interface OnCountListener {
        void onSuccess(int count);
    }

    /**
     * Interface for session actions
     */
    public interface OnSessionActionListener {
        void onSuccess(WorkoutSession session);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for loading multiple sessions
     */
    public interface OnSessionsLoadedListener {
        void onSessionsLoaded(List<WorkoutSession> sessions);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for session statistics
     */
    public interface OnSessionStatsListener {
        void onStatsLoaded(int totalSessions, int totalMinutes, int totalCalories);
        void onFailure(String errorMessage);
    }

    /**
     * Check if the current user has a specific role
     * @param role The role to check (e.g., "admin", "trainer", "nutritionist")
     * @param listener Callback for the result
     */
    public void checkUserRole(String role, final OnRoleCheckListener listener) {
        FirebaseUser user = mAuth.getCurrentUser();
        
        if (user == null) {
            listener.onRoleCheckFailed("User not authenticated");
            return;
        }
        
        usersCollection.document(user.getUid())
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    String userRole = documentSnapshot.getString("role");
                    boolean hasRole = role.equals(userRole);
                    listener.onRoleCheckComplete(hasRole);
                } else {
                    listener.onRoleCheckFailed("User document not found");
                }
            })
            .addOnFailureListener(e -> listener.onRoleCheckFailed(e.getMessage()));
    }
    
    /**
     * Check if the current user has a specific permission
     * @param permission The permission to check
     * @param listener Callback for the result
     */
    public void checkUserPermission(String permission, final OnPermissionCheckListener listener) {
        FirebaseUser user = mAuth.getCurrentUser();
        
        if (user == null) {
            listener.onPermissionCheckFailed("User not authenticated");
            return;
        }
        
        usersCollection.document(user.getUid())
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    try {
                        String role = documentSnapshot.getString("role");
                        
                        // Admin has all permissions
                        if ("admin".equals(role)) {
                            listener.onPermissionCheckComplete(true);
                            return;
                        }
                        
                        // Check permissions - handle both array and list formats
                        boolean hasPermission = false;
                        
                        Object permissionsObj = documentSnapshot.get("permissions");
                        if (permissionsObj == null) {
                            // No permissions field
                            listener.onPermissionCheckComplete(false);
                            return;
                        }
                        
                        if (permissionsObj instanceof List) {
                            // Handle List format
                            List<Object> permissionsList = (List<Object>) permissionsObj;
                            for (Object p : permissionsList) {
                                if (p instanceof String && p.equals(permission)) {
                                    hasPermission = true;
                                    break;
                                }
                            }
                        } else if (permissionsObj instanceof String[]) {
                            // Handle String array format
                            String[] permissions = (String[]) permissionsObj;
                            for (String p : permissions) {
                                if (p.equals(permission)) {
                                    hasPermission = true;
                                    break;
                                }
                            }
                        } else if (permissionsObj.getClass().isArray()) {
                            // Handle generic array format
                            Object[] permissions = (Object[]) permissionsObj;
                            for (Object p : permissions) {
                                if (p instanceof String && p.equals(permission)) {
                                    hasPermission = true;
                                    break;
                                }
                            }
                        }
                        
                        listener.onPermissionCheckComplete(hasPermission);
                    } catch (Exception e) {
                        // Handle any conversion or cast exceptions
                        Log.e(TAG, "Error checking permissions: " + e.getMessage());
                        listener.onPermissionCheckFailed("Error checking permissions: " + e.getMessage());
                    }
                } else {
                    listener.onPermissionCheckFailed("User document not found");
                }
            })
            .addOnFailureListener(e -> listener.onPermissionCheckFailed(e.getMessage()));
    }
    
    /**
     * Set user role and update permissions accordingly
     * @param userId User ID to update
     * @param role New role
     * @param listener Callback for result
     */
    public void setUserRole(String userId, String role, final OnUserActionListener listener) {
        // Get default permissions for this role
        List<String> permissions = new ArrayList<>();
        
        if ("admin".equals(role)) {
            permissions.add("read_all");
            permissions.add("write_all");
            permissions.add("manage_users");
            permissions.add("manage_content");
        } else if ("trainer".equals(role)) {
            permissions.add("manage_exercises");
            permissions.add("manage_clients");
            permissions.add("upload_media");
        } else if ("nutritionist".equals(role)) {
            permissions.add("manage_nutrition");
            permissions.add("upload_media");
        } else {
            // Regular user
            permissions.add("read_content");
        }
        
        // Update both fields atomically
        Map<String, Object> updates = new HashMap<>();
        updates.put("role", role);
        updates.put("permissions", permissions);
        
        usersCollection.document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update specific permissions for a user (admin function)
     * @param userId User to update
     * @param permissions New permissions array
     * @param listener Callback for result
     */
    public void updateUserPermissions(String userId, List<String> permissions, final OnUserActionListener listener) {
        usersCollection.document(userId)
            .update("permissions", permissions)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update specific permissions for a user (admin function) - Legacy method for backward compatibility
     * @param userId User to update
     * @param permissions New permissions array
     * @param listener Callback for result
     */
    public void updateUserPermissions(String userId, String[] permissions, final OnUserActionListener listener) {
        List<String> permissionsList = Arrays.asList(permissions);
        updateUserPermissions(userId, permissionsList, listener);
    }
    
    /**
     * Interface for role check callback
     */
    public interface OnRoleCheckListener {
        void onRoleCheckComplete(boolean hasRole);
        void onRoleCheckFailed(String errorMessage);
    }
    
    /**
     * Interface for permission check callback
     */
    public interface OnPermissionCheckListener {
        void onPermissionCheckComplete(boolean hasPermission);
        void onPermissionCheckFailed(String errorMessage);
    }

    /**
     * Interface for workout plan actions
     */
    public interface OnWorkoutPlanActionListener {
        void onSuccess(WorkoutPlan plan);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for loading workout plans
     */
    public interface OnWorkoutPlansLoadedListener {
        void onWorkoutPlansLoaded(List<WorkoutPlan> plans);
        void onFailure(String errorMessage);
    }

    /**
     * Add a new rating
     */
    public void addRating(Rating rating, final OnRatingActionListener listener) {
        ratingsCollection.add(rating)
            .addOnSuccessListener(documentReference -> {
                String ratingId = documentReference.getId();
                rating.setRatingId(ratingId);
                
                // Update document with ID
                ratingsCollection.document(ratingId)
                    .set(rating)
                    .addOnSuccessListener(aVoid -> listener.onSuccess(rating))
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Update an existing rating
     */
    public void updateRating(Rating rating, final OnRatingActionListener listener) {
        rating.updateTimestamp();
        ratingsCollection.document(rating.getRatingId())
            .set(rating)
            .addOnSuccessListener(aVoid -> listener.onSuccess(rating))
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Delete a rating
     */
    public void deleteRating(String ratingId, final OnActionListener listener) {
        ratingsCollection.document(ratingId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get all ratings
     */
    public void getAllRatings(final OnRatingsLoadedListener listener) {
        ratingsCollection.orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<Rating> ratings = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    Rating rating = document.toObject(Rating.class);
                    ratings.add(rating);
                }
                listener.onRatingsLoaded(ratings);
                
                // Also calculate and return the average rating
                float totalRating = 0;
                for (Rating r : ratings) {
                    totalRating += r.getRating();
                }
                float avgRating = ratings.isEmpty() ? 0 : totalRating / ratings.size();
                
                listener.onAverageRatingCalculated(avgRating);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Get ratings by user ID
     */
    public void getUserRatings(String userId, final OnRatingsLoadedListener listener) {
        ratingsCollection.whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<Rating> ratings = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    Rating rating = document.toObject(Rating.class);
                    ratings.add(rating);
                }
                listener.onRatingsLoaded(ratings);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Check if user has already submitted a rating
     */
    public void checkUserHasRating(String userId, final OnRatingCheckListener listener) {
        ratingsCollection.whereEqualTo("userId", userId)
            .limit(1)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    Rating rating = queryDocumentSnapshots.getDocuments().get(0).toObject(Rating.class);
                    listener.onCheckComplete(true, rating);
                } else {
                    listener.onCheckComplete(false, null);
                }
            })
            .addOnFailureListener(e -> listener.onCheckFailed(e.getMessage()));
    }
    
    // Add these interfaces to handle rating callbacks
    
    /**
     * Interface for rating actions
     */
    public interface OnRatingActionListener {
        void onSuccess(Rating rating);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for loading ratings
     */
    public interface OnRatingsLoadedListener {
        void onRatingsLoaded(List<Rating> ratings);
        void onAverageRatingCalculated(float averageRating);
        void onFailure(String errorMessage);
    }
    
    /**
     * Interface for checking if user has a rating
     */
    public interface OnRatingCheckListener {
        void onCheckComplete(boolean hasRating, Rating rating);
        void onCheckFailed(String errorMessage);
    }

    // Add a new method to create a user with email and password
    public void createUser(String email, String password, User user, final OnUserActionListener listener) {
        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    FirebaseUser firebaseUser = task.getResult().getUser();
                    if (firebaseUser != null) {
                        // Update with the real Firebase UID
                        user.setUserId(firebaseUser.getUid());
                        
                        // Save user to Firestore
                        usersCollection.document(firebaseUser.getUid())
                            .set(user)
                            .addOnSuccessListener(aVoid -> listener.onSuccess())
                            .addOnFailureListener(e -> {
                                // If saving to Firestore fails, delete the Auth user
                                firebaseUser.delete();
                                listener.onFailure(e.getMessage());
                            });
                    } else {
                        listener.onFailure("User creation failed");
                    }
                } else {
                    listener.onFailure(task.getException() != null ? 
                        task.getException().getMessage() : "User creation failed");
                }
            });
    }
    
    // Add a method to update user with a map of fields
    public void updateUser(String userId, Map<String, Object> updates, final OnUserActionListener listener) {
        usersCollection.document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    /**
     * Save a 30-day workout plan to Firestore
     */
    public void saveThirtyDayWorkoutPlan(ThirtyDayWorkoutPlan plan, final OnWorkoutPlanSavedListener listener) {
        // Log the save operation for debugging
        Log.d(TAG, "Saving workout plan: " + (plan.getPlanId() != null ? plan.getPlanId() : "new plan"));
        
        // Ensure the plan has timestamps set
        if (plan.getCreatedAt() <= 0) {
            plan.setCreatedAt(System.currentTimeMillis());
        }
        plan.setUpdatedAt(System.currentTimeMillis());
        
        // If it's a new plan (no ID), add a new document
        if (plan.getPlanId() == null || plan.getPlanId().isEmpty()) {
            Log.d(TAG, "Creating new workout plan: " + plan.getPlanName());
            
            thirtyDayWorkoutPlansCollection.add(plan)
                .addOnSuccessListener(documentReference -> {
                    // Get the new ID
                    String planId = documentReference.getId();
                    Log.d(TAG, "Created new workout plan with ID: " + planId);
                    
                    // Update the plan with the new ID
                    plan.setPlanId(planId);
                    
                    // Save it again to ensure all fields are properly updated
                    thirtyDayWorkoutPlansCollection.document(planId)
                        .set(plan)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Successfully saved workout plan with ID: " + planId);
                            listener.onSuccess(planId);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error saving workout plan after ID assignment: " + e.getMessage());
                            listener.onFailure(e.getMessage());
                        });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating new workout plan: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
        } else {
            // Update existing plan
            Log.d(TAG, "Updating existing workout plan with ID: " + plan.getPlanId());
            
            thirtyDayWorkoutPlansCollection.document(plan.getPlanId())
                .set(plan)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully updated workout plan with ID: " + plan.getPlanId());
                    listener.onSuccess(plan.getPlanId());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating workout plan: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
        }
    }

    /**
     * Get a specific 30-day workout plan by ID
     */
    public void getThirtyDayWorkoutPlan(String planId, final OnThirtyDayWorkoutPlanListener listener) {
        thirtyDayWorkoutPlansCollection.document(planId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    ThirtyDayWorkoutPlan plan = documentSnapshot.toObject(ThirtyDayWorkoutPlan.class);
                    listener.onSuccess(plan);
                } else {
                    listener.onFailure("Workout plan not found");
                }
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    /**
     * Get all 30-day workout plans
     */
    public void getAllThirtyDayWorkoutPlans(final OnThirtyDayWorkoutPlansLoadedListener listener) {
        thirtyDayWorkoutPlansCollection
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<ThirtyDayWorkoutPlan> plans = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    ThirtyDayWorkoutPlan plan = document.toObject(ThirtyDayWorkoutPlan.class);
                    plans.add(plan);
                }
                listener.onPlansLoaded(plans);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    /**
     * Get all 30-day workout plans created by a specific trainer
     */
    public void getTrainerThirtyDayWorkoutPlans(String trainerId, final OnThirtyDayWorkoutPlansLoadedListener listener) {
        thirtyDayWorkoutPlansCollection
            .whereEqualTo("trainerId", trainerId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<ThirtyDayWorkoutPlan> plans = new ArrayList<>();
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    ThirtyDayWorkoutPlan plan = document.toObject(ThirtyDayWorkoutPlan.class);
                    plans.add(plan);
                }
                listener.onPlansLoaded(plans);
            })
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    /**
     * Delete a 30-day workout plan
     */
    public void deleteThirtyDayWorkoutPlan(String planId, final OnActionListener listener) {
        thirtyDayWorkoutPlansCollection.document(planId)
            .delete()
            .addOnSuccessListener(aVoid -> listener.onSuccess())
            .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }
    
    /**
     * Interface for 30-day workout plan saved callbacks
     */
    public interface OnWorkoutPlanSavedListener {
        void onSuccess(String planId);
        void onFailure(String errorMessage);
    }

    /**
     * Interface for 30-day workout plan loaded callbacks
     */
    public interface OnThirtyDayWorkoutPlanListener {
        void onSuccess(ThirtyDayWorkoutPlan plan);
        void onFailure(String errorMessage);
    }

    /**
     * Interface for 30-day workout plans loaded callbacks
     */
    public interface OnThirtyDayWorkoutPlansLoadedListener {
        void onPlansLoaded(List<ThirtyDayWorkoutPlan> plans);
        void onFailure(String errorMessage);
    }

    // Getters and setters for assigned user
    public String getAssignedUserId() {
        return assignedUserId;
    }
    
    public void setAssignedUserId(String assignedUserId) {
        this.assignedUserId = assignedUserId;
    }
    
    public String getAssignedUserName() {
        return assignedUserName;
    }
    
    public void setAssignedUserName(String assignedUserName) {
        this.assignedUserName = assignedUserName;
    }
    
    /**
     * Assign a workout plan to a specific user
     * @param planId The ID of the plan to assign
     * @param userId The ID of the user to assign the plan to
     * @param userName The name of the user to assign the plan to (optional)
     * @param listener Callback for result
     */
    public void assignWorkoutPlanToUser(String planId, String userId, String userName, final OnActionListener listener) {
        if (planId == null || planId.isEmpty() || userId == null || userId.isEmpty()) {
            if (listener != null) {
                listener.onFailure("Invalid plan ID or user ID");
            }
            return;
        }
        
        // Create a map of fields to update
        Map<String, Object> updates = new HashMap<>();
        updates.put("assignedUserId", userId);
        if (userName != null && !userName.isEmpty()) {
            updates.put("assignedUserName", userName);
        }
        
        // Log the assignment for debugging
        Log.d(TAG, "Assigning workout plan: " + planId + " to user: " + userId);
        
        // Update the plan document in Firestore
        thirtyDayWorkoutPlansCollection.document(planId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Successfully assigned workout plan: " + planId + " to user: " + userId);
                if (listener != null) {
                    listener.onSuccess();
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error assigning workout plan: " + e.getMessage());
                if (listener != null) {
                    listener.onFailure("Failed to assign workout plan: " + e.getMessage());
                }
            });
    }
    
    /**
     * Get all workout plans assigned to a specific user
     * @param userId The user ID to fetch plans for
     * @param listener The callback to handle the result
     */
    public void getUserAssignedThirtyDayWorkoutPlans(String userId, final OnThirtyDayWorkoutPlansLoadedListener listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) {
                listener.onFailure("Invalid user ID");
            }
            return;
        }

        // Log the query for debugging
        Log.d(TAG, "Querying workout plans for user: " + userId);

        thirtyDayWorkoutPlansCollection
                .whereEqualTo("assignedUserId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<ThirtyDayWorkoutPlan> plans = new ArrayList<>();
                    Log.d(TAG, "Found " + queryDocumentSnapshots.size() + " workout plans for user: " + userId);
                    
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            ThirtyDayWorkoutPlan plan = document.toObject(ThirtyDayWorkoutPlan.class);
                            plans.add(plan);
                            Log.d(TAG, "Added plan: " + plan.getPlanName() + " with ID: " + plan.getPlanId());
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing workout plan document: " + e.getMessage());
                        }
                    }
                    
                    if (listener != null) {
                        listener.onPlansLoaded(plans);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting workout plans for user: " + userId + ", error: " + e.getMessage());
                    if (listener != null) {
                        listener.onFailure(e.getMessage());
                    }
                });
    }
    
    /**
     * Start a workout session from a 30-day workout plan
     */
    public void startThirtyDayWorkoutSession(String userId, String planId, int dayNumber, final OnSessionActionListener listener) {
        if (userId == null || userId.isEmpty() || planId == null || planId.isEmpty() || dayNumber < 1 || dayNumber > 30) {
            if (listener != null) {
                listener.onFailure("Invalid parameters for starting workout session");
            }
            return;
        }

        // First, get the workout plan to get workout details
        getThirtyDayWorkoutPlan(planId, new OnThirtyDayWorkoutPlanListener() {
            @Override
            public void onSuccess(ThirtyDayWorkoutPlan plan) {
                // Check if the workout is defined for this day
                if (!plan.hasDayWorkout(dayNumber)) {
                    if (listener != null) {
                        listener.onFailure("No workout defined for day " + dayNumber);
                    }
                    return;
                }

                // Get the workout details for this day
                ThirtyDayWorkoutPlan.WorkoutDay workoutDay = plan.getWorkoutDay(dayNumber);
                
                // Create a new workout session
                WorkoutSession session = new WorkoutSession();
                session.setUserId(userId);
                session.setWorkoutType(plan.getPlanName() + " - Day " + dayNumber);
                session.setWorkoutDescription(workoutDay.getDescription());
                session.setCategory(workoutDay.getCategory());
                session.setDifficulty(workoutDay.getDifficulty());
                session.setStartTime(new Date());
                session.setInProgress(true);
                session.setStatus("in_progress");
                
                // Store reference to the source plan and day
                session.setSourcePlanId(planId);
                session.setSourceDayNumber(dayNumber);
                
                // Save this session to Firestore
                String sessionId = sessionCollection.document().getId();
                session.setSessionId(sessionId);
                
                sessionCollection.document(sessionId)
                    .set(session)
                    .addOnSuccessListener(aVoid -> {
                        if (listener != null) {
                            listener.onSuccess(session);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (listener != null) {
                            listener.onFailure("Failed to save workout session: " + e.getMessage());
                        }
                    });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (listener != null) {
                    listener.onFailure("Failed to load workout plan: " + errorMessage);
                }
            }
        });
    }
} 