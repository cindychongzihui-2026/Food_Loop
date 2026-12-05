package service;

import model.User;
import model.Student;
import model.Cafeteria;
import model.Admin;

import util.FileManager;
import util.PasswordUtil;

import exception.DuplicateUserException;
import exception.InvalidLoginException;
import exception.InvalidSessionException;

import java.io.IOException;
import java.util.UUID;

import exception.StorageFullException;

public class UserService {

    // Maximum number of users
    private static final int MAX_USERS = 500;

    // File used to store user information
    private static final String USER_FILE = "data/users.txt";

    // Store users using an array
    private User[] users = new User[MAX_USERS];
    private int userCount = 0;

    // Store active login sessions
    private String[] sessionTokens = new String[MAX_USERS];
    private User[] sessionUsers = new User[MAX_USERS];
    private int sessionCount = 0;

    // Constructor
    public UserService() throws IOException {
        loadUsers();
        initializeDefaultAdmin();
    }

    // Initialize the first admin only when no admin exists
    private void initializeDefaultAdmin() throws IOException {

        // Keep existing admin accounts unchanged
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Admin) {
                return;
            }
        }

        // Read initial admin information from environment variables
        String name = System.getenv("FOODLOOP_ADMIN_NAME");
        String email = System.getenv("FOODLOOP_ADMIN_EMAIL");
        String password = System.getenv("FOODLOOP_ADMIN_PASSWORD");

        // If all variables are missing, skip initialization
        if (name == null && email == null && password == null) {
            System.out.println(
                "WARNING: No admin account found. "
                + "Set FOODLOOP_ADMIN_NAME, FOODLOOP_ADMIN_EMAIL "
                + "and FOODLOOP_ADMIN_PASSWORD to initialize one."
            );
            return;
        }

        // All three variables are required
        if (!isValidField(name)
                || !isValidField(email)
                || !isValidField(password)) {

            throw new IOException(
                "Invalid initial admin configuration."
            );
        }

        name = name.trim();
        email = email.trim().toLowerCase();

        // Check whether the email is already used
        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equalsIgnoreCase(email)) {
                throw new IOException(
                    "Initial admin email is already registered."
                );
            }
        }

        // Check user capacity
        if (userCount >= MAX_USERS) {
            throw new IOException(
                "Cannot initialize admin: user storage is full."
            );
        }

        // Create the first admin
        String userId = UUID.randomUUID().toString();
        String passwordHash = PasswordUtil.hashPassword(password);

        Admin admin = new Admin(
            userId,
            name,
            email,
            passwordHash,
            true
        );

        // Add admin to the user array
        users[userCount] = admin;
        userCount++;

        // Save admin to users.txt
        try {
            saveUsers();
            System.out.println("Initial admin account created successfully.");
        } catch (IOException e) {
            userCount--;
            users[userCount] = null;
            throw e;
        }
    }

    // Load users from users.txt
    private void loadUsers() throws IOException {

        String[] records = FileManager.readLines(USER_FILE, MAX_USERS);

        for (int i = 0; i < records.length; i++) {

            String line = records[i];
            String[] fields = line.split("\\|", -1);

            // Every user record must contain exactly 9 fields
            if (fields.length != 9) {
                throw new IOException(
                        "Invalid user record at line " + (i + 1)
                        + ". Found " + fields.length + " fields."
                );
            }

            String userId = fields[0];
            String role = fields[1];
            String name = fields[2];
            String email = fields[3];
            String passwordHash = fields[4];

            // Validate required fields
            if (userId.isEmpty() || role.isEmpty()
                    || name.isEmpty() || email.isEmpty()
                    || passwordHash.isEmpty()) {

                throw new IOException(
                        "Missing required user data at line " + (i + 1)
                );
            }

            // Validate active status
            boolean active;

            if (fields[5].equalsIgnoreCase("true")) {
                active = true;
            } else if (fields[5].equalsIgnoreCase("false")) {
                active = false;
            } else {
                throw new IOException(
                        "Invalid active status at line " + (i + 1)
                );
            }

            User user;

            // Create the correct User subclass
            switch (role) {

                case "STUDENT":

                    if (fields[6].isEmpty()
                            || !fields[7].isEmpty()
                            || !fields[8].isEmpty()) {

                        throw new IOException(
                                "Invalid student record at line " + (i + 1)
                        );
                    }

                    user = new Student(
                            userId, name, email, passwordHash,
                            active, fields[6]
                    );
                    break;

                case "CAFETERIA":

                    if (!fields[6].isEmpty()
                            || fields[7].isEmpty()
                            || fields[8].isEmpty()) {

                        throw new IOException(
                                "Invalid cafeteria record at line " + (i + 1)
                        );
                    }

                    user = new Cafeteria(
                            userId, name, email, passwordHash,
                            active, fields[7], fields[8]
                    );
                    break;

                case "ADMIN":

                    if (!fields[6].isEmpty()
                            || !fields[7].isEmpty()
                            || !fields[8].isEmpty()) {

                        throw new IOException(
                                "Invalid admin record at line " + (i + 1)
                        );
                    }

                    user = new Admin(
                            userId, name, email, passwordHash, active
                    );
                    break;

                default:
                    throw new IOException(
                            "Unknown user role at line " + (i + 1)
                    );
            }

            // Check duplicate user ID and email
            for (int j = 0; j < userCount; j++) {

                if (users[j].getUserId().equals(userId)) {
                    throw new IOException(
                            "Duplicate user ID at line " + (i + 1)
                    );
                }

                if (users[j].getEmail().equalsIgnoreCase(email)) {
                    throw new IOException(
                            "Duplicate email at line " + (i + 1)
                    );
                }
            }

            // Check user capacity
            if (userCount >= MAX_USERS) {
                throw new IOException("User storage is full.");
            }

            users[userCount] = user;
            userCount++;
        }
    }



    // Check whether a field contains valid text
    private boolean isValidField(String value) {

        return value != null
                && !value.trim().isEmpty()
                && !value.contains("|")
                && !value.contains("\n")
                && !value.contains("\r");
    }

    // Register a new student
    public Student registerStudent(
            String name,
            String email,
            String password,
            String matricNo
    ) throws DuplicateUserException, StorageFullException, IOException {

        // Check required fields
        if (!isValidField(name)
                || !isValidField(email)
                || !isValidField(password)
                || !isValidField(matricNo)) {

            throw new IllegalArgumentException(
                "All student information is required."
            );
        }

        // Check minimum password length
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                "Password must be at least 8 characters."
            );
        }

        // Normalize user information
        name = name.trim();
        email = email.trim().toLowerCase();
        matricNo = matricNo.trim();

        // Check whether email already exists
        for (int i = 0; i < userCount; i++) {

            if (users[i].getEmail().equalsIgnoreCase(email)) {
                throw new DuplicateUserException(
                    "Email is already registered."
                );
            }
        }

        // Check user capacity
        if (userCount >= MAX_USERS) {
        throw new StorageFullException("User storage is full.");
        }

        // Generate user ID
        String userId = UUID.randomUUID().toString();

        // Hash password
        String passwordHash = PasswordUtil.hashPassword(password);

        // Create student object
        Student student = new Student(
            userId,
            name,
            email,
            passwordHash,
            true,
            matricNo
        );

        // Add student to array
        users[userCount] = student;
        userCount++;

        // Save users to file
        try {
            saveUsers();
        } catch (IOException e) {
            userCount--;
            users[userCount] = null;
            throw e;
        }

        return student;
    }


    // Register a new cafeteria
    public Cafeteria registerCafeteria(
            String name,
            String email,
            String password,
            String cafeteriaName,
            String location
    ) throws DuplicateUserException, StorageFullException, IOException {

        // Check required fields
        if (!isValidField(name)
                || !isValidField(email)
                || !isValidField(password)
                || !isValidField(cafeteriaName)
                || !isValidField(location)) {

            throw new IllegalArgumentException(
                "All cafeteria information is required."
            );
        }

        // Check minimum password length
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                "Password must be at least 8 characters."
            );
        }

        // Normalize user information
        name = name.trim();
        email = email.trim().toLowerCase();
        cafeteriaName = cafeteriaName.trim();
        location = location.trim();

        // Check whether email already exists
        for (int i = 0; i < userCount; i++) {

            if (users[i].getEmail().equalsIgnoreCase(email)) {
                throw new DuplicateUserException(
                    "Email is already registered."
                );
            }
        }

        // Check user capacity
        if (userCount >= MAX_USERS) {
        throw new StorageFullException("User storage is full.");
        }

        // Generate user ID
        String userId = UUID.randomUUID().toString();

        // Hash password
        String passwordHash = PasswordUtil.hashPassword(password);

        // Create cafeteria object
        Cafeteria cafeteria = new Cafeteria(
            userId,
            name,
            email,
            passwordHash,
            true,
            cafeteriaName,
            location
        );

        // Add cafeteria to array
        users[userCount] = cafeteria;
        userCount++;

        // Save users to file
        try {
            saveUsers();
        } catch (IOException e) {
            userCount--;
            users[userCount] = null;
            throw e;
        }

        return cafeteria;
    }

    // Login
    public String login(String email, String password)
            throws InvalidLoginException {

        // Check whether the input is valid
        if (!isValidField(email) || !isValidField(password)) {
            throw new InvalidLoginException("Invalid email or password.");
        }

        email = email.trim().toLowerCase();

        // Find the user by email
        User foundUser = null;

        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equalsIgnoreCase(email)) {
                foundUser = users[i];
                break;
            }
        }

        // Check whether the user exists and password is correct
        if (foundUser == null || !foundUser.verifyPassword(password)) {
            throw new InvalidLoginException("Invalid email or password.");
        }

        // Check whether the account is active
        if (!foundUser.isActive()) {
            throw new InvalidLoginException("Invalid email or password.");
        }

        // Check session capacity
        if (sessionCount >= MAX_USERS) {
            throw new IllegalStateException("Too many active sessions.");
        }

        // Generate a session token
        String token = UUID.randomUUID().toString();

        // Store the session
        sessionTokens[sessionCount] = token;
        sessionUsers[sessionCount] = foundUser;
        sessionCount++;

        return token;
    }

    // Authenticate a user using session token
    public User authenticate(String token)
        throws InvalidSessionException {

        // Check whether the token is valid
        if (!isValidField(token)) {
            throw new InvalidSessionException("Invalid session token.");
        }

        // Find the session
        for (int i = 0; i < sessionCount; i++) {

            if (sessionTokens[i].equals(token)) {

                User user = sessionUsers[i];

                // Check whether the account is still active
                if (!user.isActive()) {
                    throw new InvalidSessionException("Account is inactive.");
                }

                return user;
            }
        }

        throw new InvalidSessionException("Invalid session token.");
    }

    // Logout a user
    public void logout(String token) throws InvalidSessionException {

        // Check whether the token is valid
        if (!isValidField(token)) {
            throw new InvalidSessionException("Invalid session token.");
        }

        // Find the session
        for (int i = 0; i < sessionCount; i++) {

            if (sessionTokens[i].equals(token)) {

                // Remove the session by shifting remaining elements
                for (int j = i; j < sessionCount - 1; j++) {
                    sessionTokens[j] = sessionTokens[j + 1];
                    sessionUsers[j] = sessionUsers[j + 1];
                }

                // Clear the last position
                sessionCount--;
                sessionTokens[sessionCount] = null;
                sessionUsers[sessionCount] = null;

                return;
            }
        }

        throw new InvalidSessionException("Invalid session token.");
    }

    // Find a user by ID
    public User findById(String userId) {

        // Check whether the ID is valid
        if (!isValidField(userId)) {
            return null;
        }

        // Search for the user
        for (int i = 0; i < userCount; i++) {

            if (users[i].getUserId().equals(userId)) {
                return users[i];
            }
        }

        // User not found
        return null;
    }


    
    // Update user profile
    public void updateProfile(User actor, String name)
            throws InvalidLoginException, IOException {

        // Verify user session
        User user = verifyAuthenticatedUser(actor);

        // Check whether the name is valid
        if (!isValidField(name)) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }

        // Store the old name in case saving fails
        String oldName = user.getName();

        // Update the name
        user.setName(name.trim());

        // Save changes to users.txt
        try {
            saveUsers();
        } catch (IOException e) {
            user.setName(oldName);
            throw e;
        }
    }

   
    public void changePassword(User actor, String oldPassword,
                                String newPassword)
            throws InvalidLoginException, IOException {

        // Verify user session
        User user = verifyAuthenticatedUser(actor);

        // Validate passwords
        if (!isValidField(oldPassword) || !isValidField(newPassword)) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        // Check minimum password length
        if (newPassword.length() < 8) {
            throw new IllegalArgumentException(
                "Password must be at least 8 characters."
            );
        }

        // Verify the old password
        if (!user.verifyPassword(oldPassword)) {
            throw new InvalidLoginException("Incorrect old password.");
        }

        // Generate a new password hash
        String newHash = PasswordUtil.hashPassword(newPassword);

        // Keep the old hash for rollback
        String oldHash = user.updatePasswordHash(newHash);

        // Save changes first
        try {
            saveUsers();
        } catch (IOException e) {
            user.updatePasswordHash(oldHash);
            throw e;
        }

        // Invalidate all sessions belonging to this user
        for (int i = sessionCount - 1; i >= 0; i--) {
            if (sessionUsers[i] == user) {
                for (int j = i; j < sessionCount - 1; j++) {
                    sessionTokens[j] = sessionTokens[j + 1];
                    sessionUsers[j] = sessionUsers[j + 1];
                }

                sessionCount--;
                sessionTokens[sessionCount] = null;
                sessionUsers[sessionCount] = null;
            }
        }

    }

    // Verify whether the actor is an authenticated user
    private User verifyAuthenticatedUser(User actor)
            throws InvalidLoginException {

        // Check whether the actor exists
        if (actor == null) {
            throw new InvalidLoginException("Invalid session.");
        }

        // Check whether the actor belongs to an active session
        boolean authenticated = false;

        for (int i = 0; i < sessionCount; i++) {

            if (sessionUsers[i] == actor) {
                authenticated = true;
                break;
            }
        }

        if (!authenticated) {
            throw new InvalidLoginException("Invalid session.");
        }

        // Find the actual user in the system
        User user = findById(actor.getUserId());

        // Verify user identity and account status
        if (user != actor || !user.isActive()) {
            throw new InvalidLoginException("Invalid session.");
        }

        return user;
    }



    // Verify whether the actor is an authenticated Admin
    private User verifyAdmin(User actor) {

        // Check whether the actor exists
        if (actor == null) {
            throw new SecurityException("Access denied.");
        }

        // Check whether the actor belongs to an active session
        boolean authenticated = false;

        for (int i = 0; i < sessionCount; i++) {

            if (sessionUsers[i] == actor) {
                authenticated = true;
                break;
            }
        }

        if (!authenticated) {
            throw new SecurityException("Invalid session.");
        }

        // Find the actual user in the system
        User admin = findById(actor.getUserId());

        // Verify Admin role and account status
        if (admin != actor
                || !(admin instanceof Admin)
                || !admin.isActive()) {

            throw new SecurityException(
                "Only active admins can perform this action."
            );
        }

        return admin;
    }





    // List all users (Admin only)
    public User[] listUsers(User actor) {

        // Verify Admin permission
        verifyAdmin(actor);

        // Copy users into a new array
        User[] result = new User[userCount];

        for (int i = 0; i < userCount; i++) {
            result[i] = users[i];
        }

        return result;
    }


 
    // Activate or deactivate a user (Admin only)
    public void setActive(
            User actor,
            String userId,
            boolean active
    ) throws IOException {

        // Verify Admin permission
        User admin = verifyAdmin(actor);

        // Find the target user
        User target = findById(userId);

        if (target == null) {
            throw new IllegalArgumentException("User not found.");
        }

        // Prevent Admin from deactivating their own account
        if (admin.getUserId().equals(target.getUserId()) && !active) {
            throw new IllegalArgumentException(
                "Admin cannot deactivate their own account."
            );
        }

        // Store the original status
        boolean oldStatus = target.isActive();

        // Update account status
        target.setActive(active);

        // Save changes
        try {
            saveUsers();
        } catch (IOException e) {
            target.setActive(oldStatus);
            throw e;
        }

        // Invalidate all sessions when account is deactivated
        if (!active) {
            for (int i = sessionCount - 1; i >= 0; i--) {
                if (sessionUsers[i] == target) {
                    for (int j = i; j < sessionCount - 1; j++) {
                        sessionTokens[j] = sessionTokens[j + 1];
                        sessionUsers[j] = sessionUsers[j + 1];
                    }

                    sessionCount--;
                    sessionTokens[sessionCount] = null;
                    sessionUsers[sessionCount] = null;
                }
            }
        }
    }




    
        
    // Save all users to users.txt
    private void saveUsers() throws IOException {

        String[] records = new String[userCount];

        for (int i = 0; i < userCount; i++) {

            User user = users[i];
            String roleFields = "||";

            if (user instanceof Student) {

                Student student = (Student) user;
                roleFields = student.getMatricNo() + "||";

            } else if (user instanceof Cafeteria) {

                Cafeteria cafeteria = (Cafeteria) user;

                roleFields = "|"
                        + cafeteria.getCafeteriaName() + "|"
                        + cafeteria.getLocation();
            }

            records[i] = user.toDataRecord(roleFields);

            // Validate generated record
            int fieldCount = records[i].split("\\|", -1).length;

            if (fieldCount != 9) {
                throw new IOException(
                        "Invalid generated record for "
                        + user.getRole()
                );
            }
        }

        // Save records
        FileManager.writeAtomically(
                USER_FILE,
                records,
                userCount
        );
    }

}



