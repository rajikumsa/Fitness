package com.arsiuniversity.fitness.model;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * User model class for storing user data in Firestore
 */
public class User {
    private String userId;
    private String fullName;
    private String email;
    private int age;
    private String role; // Expanded to: "user", "admin", "trainer", "nutritionist"
    private boolean active;
    private Date createdAt;
    private Date lastLogin;
    private List<String> permissions; // Changed from String[] to List<String> for Firestore compatibility
    private String educationalDocUrl; // URL to educational documents for trainers and nutritionists
    // User profile image fields
    private String profileImageUrl;
    private String profileImageCloudinaryId;

    // Default constructor required for Firestore
    public User() {
    }

    /**
     * Constructor for creating a new user
     */
    public User(String userId, String fullName, String email, int age, String role, boolean active) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.age = age;
        this.role = role;
        this.active = active;
        this.createdAt = new Date();
        this.lastLogin = new Date();
        this.permissions = getDefaultPermissionsForRole(role);
        this.educationalDocUrl = "";
    }

    // Getters and setters

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
        // Update permissions when role changes
        this.permissions = getDefaultPermissionsForRole(role);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getLastLogin() {
        return lastLogin;
    }

    public void setLastLogin(Date lastLogin) {
        this.lastLogin = lastLogin;
    }

    /**
     * Get the URL to the educational document
     * @return URL to educational document or empty string if not set
     */
    public String getEducationalDocUrl() {
        return educationalDocUrl != null ? educationalDocUrl : "";
    }

    /**
     * Set the URL to the educational document
     * @param educationalDocUrl URL to educational document
     */
    public void setEducationalDocUrl(String educationalDocUrl) {
        this.educationalDocUrl = educationalDocUrl;
    }

    // For backward compatibility with code that expects String[]
    @Exclude
    public String[] getPermissionsArray() {
        if (permissions == null) return new String[0];
        return permissions.toArray(new String[0]);
    }
    
    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }
    
    // For backward compatibility with code that sets String[]
    public void setPermissionsArray(String[] permissions) {
        if (permissions == null) {
            this.permissions = new ArrayList<>();
        } else {
            this.permissions = Arrays.asList(permissions);
        }
    }

    /**
     * Check if the user has admin role
     */
    @Exclude
    public boolean isAdmin() {
        return "admin".equals(role);
    }

    /**
     * Check if the user is a trainer
     */
    @Exclude
    public boolean isTrainer() {
        return "trainer".equals(role);
    }

    /**
     * Check if the user is a nutritionist
     */
    @Exclude
    public boolean isNutritionist() {
        return "nutritionist".equals(role);
    }

    /**
     * Check if user has a specific permission
     */
    @Exclude
    public boolean hasPermission(String permission) {
        if (permissions == null) return false;
        
        return permissions.contains(permission);
    }

    /**
     * Update last login time
     */
    public void updateLastLogin() {
        this.lastLogin = new Date();
    }
    
    /**
     * Get default permissions based on role
     */
    private List<String> getDefaultPermissionsForRole(String role) {
        List<String> rolePermissions = new ArrayList<>();
        
        if ("admin".equals(role)) {
            rolePermissions.add("read_all");
            rolePermissions.add("write_all");
            rolePermissions.add("manage_users");
            rolePermissions.add("manage_content");
        } else if ("trainer".equals(role)) {
            rolePermissions.add("manage_exercises");
            rolePermissions.add("manage_clients");
            rolePermissions.add("upload_media");
        } else if ("nutritionist".equals(role)) {
            rolePermissions.add("manage_nutrition");
            rolePermissions.add("upload_media");
        } else {
            // Regular user
            rolePermissions.add("read_content");
        }
        
        return rolePermissions;
    }

    // Getters and Setters for profile image fields
    public String getProfileImageUrl() {
        return profileImageUrl;
    }
    
    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }
    
    public String getProfileImageCloudinaryId() {
        return profileImageCloudinaryId;
    }
    
    public void setProfileImageCloudinaryId(String profileImageCloudinaryId) {
        this.profileImageCloudinaryId = profileImageCloudinaryId;
    }
} 