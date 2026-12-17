package com.localsathi.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.localsathi.app.model.ExpenseLog;
import com.localsathi.app.model.FeedbackItem;
import com.localsathi.app.model.ReviewItem;
import com.localsathi.app.model.TripRecord;
import com.localsathi.app.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Self-contained SQLite Backend inside the APK.
 * Replaces external Express + MongoDB server so the app runs standalone with zero hosting.
 */
public class LocalSathiDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "localsathi_local.db";
    private static final int DB_VERSION = 1;
    private static LocalSathiDbHelper instance;

    public static synchronized LocalSathiDbHelper getInstance(Context ctx) {
        if (instance == null) {
            instance = new LocalSathiDbHelper(ctx.getApplicationContext());
        }
        return instance;
    }

    private LocalSathiDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "username TEXT UNIQUE NOT NULL," +
                "email TEXT UNIQUE NOT NULL," +
                "password_salt TEXT NOT NULL," +
                "password_hash TEXT NOT NULL," +
                "phone TEXT DEFAULT ''," +
                "dob TEXT DEFAULT ''," +
                "gender TEXT DEFAULT 'other'," +
                "bio TEXT DEFAULT ''," +
                "budget TEXT DEFAULT 'comfort'," +
                "created_at INTEGER)");

        db.execSQL("CREATE TABLE favorites (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "place_key TEXT NOT NULL," +
                "UNIQUE(user_id, place_key))");

        db.execSQL("CREATE TABLE badges (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "icon TEXT NOT NULL," +
                "description TEXT," +
                "unlocked_at INTEGER," +
                "UNIQUE(user_id, name))");

        db.execSQL("CREATE TABLE trips (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "origin TEXT NOT NULL," +
                "destination TEXT NOT NULL," +
                "mode TEXT NOT NULL," +
                "distance TEXT NOT NULL," +
                "cost TEXT NOT NULL," +
                "created_at INTEGER)");

        db.execSQL("CREATE TABLE reviews (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "place_id TEXT NOT NULL," +
                "place_name TEXT NOT NULL," +
                "user_name TEXT NOT NULL," +
                "rating INTEGER NOT NULL," +
                "comment TEXT NOT NULL," +
                "created_at INTEGER)");

        db.execSQL("CREATE TABLE feedback (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER," +
                "user_name TEXT NOT NULL," +
                "rating INTEGER NOT NULL," +
                "problem TEXT," +
                "suggestion TEXT," +
                "created_at INTEGER)");

        db.execSQL("CREATE TABLE expenses (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "amount INTEGER NOT NULL," +
                "category TEXT NOT NULL," +
                "note TEXT," +
                "date_label TEXT)");

        db.execSQL("CREATE TABLE contacts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "email TEXT NOT NULL," +
                "subject TEXT," +
                "message TEXT NOT NULL," +
                "created_at INTEGER)");

        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS favorites");
        db.execSQL("DROP TABLE IF EXISTS badges");
        db.execSQL("DROP TABLE IF EXISTS trips");
        db.execSQL("DROP TABLE IF EXISTS reviews");
        db.execSQL("DROP TABLE IF EXISTS feedback");
        db.execSQL("DROP TABLE IF EXISTS expenses");
        db.execSQL("DROP TABLE IF EXISTS contacts");
        onCreate(db);
    }

    private void seedInitialData(SQLiteDatabase db) {
        long now = System.currentTimeMillis();

        insertFeedbackRow(db, 0, "Rahul S.", 5, "", "Marine Drive sunset & Local Train fare estimates are super accurate!", now - 86400000L * 3);
        insertFeedbackRow(db, 0, "Anjali P.", 5, "", "Saved me from paying extra taxi fare near Colaba Causeway.", now - 86400000L * 2);
        insertFeedbackRow(db, 0, "Aarav K.", 4, "", "City Guide tide & Monday closure tips are really helpful!", now - 86400000L);

        insertReviewRow(db, "general_mumbai", "Mumbai Guide", "Rahul S.", 5, "The sunset at Marine Drive is magical. Queen's necklace view never gets old!", now - 86400000L * 4);
        insertReviewRow(db, "general_mumbai", "Mumbai Guide", "Anjali P.", 5, "Colaba Causeway is great for shopping, and CSMT looks stunning at night.", now - 86400000L * 2);
    }

    private void insertFeedbackRow(SQLiteDatabase db, long userId, String userName, int rating, String problem, String suggestion, long time) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("user_name", userName);
        cv.put("rating", rating);
        cv.put("problem", problem);
        cv.put("suggestion", suggestion);
        cv.put("created_at", time);
        db.insert("feedback", null, cv);
    }

    private void insertReviewRow(SQLiteDatabase db, String placeId, String placeName, String userName, int rating, String comment, long time) {
        ContentValues cv = new ContentValues();
        cv.put("place_id", placeId);
        cv.put("place_name", placeName);
        cv.put("user_name", userName);
        cv.put("rating", rating);
        cv.put("comment", comment);
        cv.put("created_at", time);
        db.insert("reviews", null, cv);
    }

    // ==================== AUTH & USERS ====================

    private String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return password;
        }
    }

    public User signup(String name, String username, String email, String password, String gender) {
        SQLiteDatabase db = getWritableDatabase();
        String cleanUser = username.trim().toLowerCase();
        String cleanEmail = email.trim().toLowerCase();

        Cursor c = db.rawQuery("SELECT id FROM users WHERE email=? OR username=?", new String[]{cleanEmail, cleanUser});
        boolean exists = c.moveToFirst();
        c.close();
        if (exists) return null;

        String salt = generateSalt();
        String hash = hashPassword(password, salt);

        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("username", cleanUser);
        cv.put("email", cleanEmail);
        cv.put("password_salt", salt);
        cv.put("password_hash", hash);
        cv.put("gender", gender != null ? gender.toLowerCase() : "other");
        cv.put("created_at", System.currentTimeMillis());

        long id = db.insert("users", null, cv);
        if (id <= 0) return null;
        return getUserById(id);
    }

    public User login(String emailOrUsername, String password) {
        SQLiteDatabase db = getReadableDatabase();
        String key = emailOrUsername.trim().toLowerCase();
        Cursor c = db.rawQuery(
                "SELECT id, password_salt, password_hash FROM users WHERE email=? OR username=?",
                new String[]{key, key});
        try {
            if (c.moveToFirst()) {
                long id = c.getLong(0);
                String salt = c.getString(1);
                String expectedHash = c.getString(2);
                if (expectedHash.equals(hashPassword(password, salt))) {
                    return getUserById(id);
                }
            }
            return null;
        } finally {
            c.close();
        }
    }

    public User getUserById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, username, email, phone, dob, gender, bio, budget FROM users WHERE id=?",
                new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                User u = new User();
                u.id = c.getLong(0);
                u.name = c.getString(1);
                u.username = c.getString(2);
                u.email = c.getString(3);
                u.phone = c.getString(4);
                u.dob = c.getString(5);
                u.gender = c.getString(6);
                u.bio = c.getString(7);
                u.budget = c.getString(8);
                return u;
            }
            return null;
        } finally {
            c.close();
        }
    }

    public boolean updateProfile(long userId, String name, String phone, String dob, String gender, String bio) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("dob", dob);
        cv.put("gender", gender);
        cv.put("bio", bio);
        return db.update("users", cv, "id=?", new String[]{String.valueOf(userId)}) > 0;
    }

    public boolean changePassword(long userId, String oldPass, String newPass) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT password_salt, password_hash FROM users WHERE id=?", new String[]{String.valueOf(userId)});
        boolean valid = false;
        if (c.moveToFirst()) {
            valid = c.getString(1).equals(hashPassword(oldPass, c.getString(0)));
        }
        c.close();
        if (!valid) return false;

        String newSalt = generateSalt();
        ContentValues cv = new ContentValues();
        cv.put("password_salt", newSalt);
        cv.put("password_hash", hashPassword(newPass, newSalt));
        return db.update("users", cv, "id=?", new String[]{String.valueOf(userId)}) > 0;
    }

    public void deleteAccount(long userId) {
        SQLiteDatabase db = getWritableDatabase();
        String[] arg = new String[]{String.valueOf(userId)};
        db.delete("favorites", "user_id=?", arg);
        db.delete("badges", "user_id=?", arg);
        db.delete("trips", "user_id=?", arg);
        db.delete("expenses", "user_id=?", arg);
        db.delete("users", "id=?", arg);
    }

    // ==================== FAVORITES & BADGES ====================

    public List<String> getFavorites(long userId) {
        List<String> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT place_key FROM favorites WHERE user_id=?", new String[]{String.valueOf(userId)});
        while (c.moveToNext()) list.add(c.getString(0));
        c.close();
        return list;
    }

    public boolean toggleFavorite(long userId, String placeKey) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM favorites WHERE user_id=? AND place_key=?", new String[]{String.valueOf(userId), placeKey});
        boolean exists = c.moveToFirst();
        c.close();

        if (exists) {
            db.delete("favorites", "user_id=? AND place_key=?", new String[]{String.valueOf(userId), placeKey});
            return false;
        } else {
            ContentValues cv = new ContentValues();
            cv.put("user_id", userId);
            cv.put("place_key", placeKey);
            db.insert("favorites", null, cv);

            if (getFavorites(userId).size() >= 3) {
                unlockBadge(userId, "Mumbai Explorer", "🏆", "Unlocked for favoriting 3 iconic Mumbai places!");
            }
            return true;
        }
    }

    public void unlockBadge(long userId, String name, String icon, String desc) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("name", name);
        cv.put("icon", icon);
        cv.put("description", desc);
        cv.put("unlocked_at", System.currentTimeMillis());
        db.insertWithOnConflict("badges", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<String> getBadgeSummaries(long userId) {
        List<String> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT icon, name, description FROM badges WHERE user_id=?", new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            list.add(c.getString(0) + " " + c.getString(1) + " — " + c.getString(2));
        }
        c.close();
        return list;
    }

    // ==================== TRIPS ====================

    public void saveTrip(long userId, String from, String to, String mode, String distance, String cost) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("origin", from);
        cv.put("destination", to);
        cv.put("mode", mode);
        cv.put("distance", distance);
        cv.put("cost", cost);
        cv.put("created_at", System.currentTimeMillis());
        db.insert("trips", null, cv);
    }

    public List<TripRecord> getTrips(long userId) {
        List<TripRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, user_id, origin, destination, mode, distance, cost, created_at FROM trips WHERE user_id=? ORDER BY created_at DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            TripRecord t = new TripRecord();
            t.id = c.getLong(0);
            t.userId = c.getLong(1);
            t.from = c.getString(2);
            t.to = c.getString(3);
            t.mode = c.getString(4);
            t.distance = c.getString(5);
            t.cost = c.getString(6);
            t.createdAt = c.getLong(7);
            list.add(t);
        }
        c.close();
        return list;
    }

    public void clearTrips(long userId) {
        getWritableDatabase().delete("trips", "user_id=?", new String[]{String.valueOf(userId)});
    }

    public void deleteTrip(long tripId) {
        getWritableDatabase().delete("trips", "id=?", new String[]{String.valueOf(tripId)});
    }

    // ==================== REVIEWS, FEEDBACK & CONTACTS ====================

    public void addReview(String placeId, String placeName, String userName, int rating, String comment) {
        insertReviewRow(getWritableDatabase(), placeId, placeName, userName, rating, comment, System.currentTimeMillis());
    }

    public List<ReviewItem> getReviews(String placeId) {
        List<ReviewItem> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, place_id, place_name, user_name, rating, comment, created_at FROM reviews WHERE place_id=? ORDER BY created_at DESC",
                new String[]{placeId});
        while (c.moveToNext()) {
            ReviewItem r = new ReviewItem();
            r.id = c.getLong(0);
            r.placeId = c.getString(1);
            r.placeName = c.getString(2);
            r.userName = c.getString(3);
            r.rating = c.getInt(4);
            r.comment = c.getString(5);
            r.createdAt = c.getLong(6);
            list.add(r);
        }
        c.close();
        return list;
    }

    public void addFeedback(long userId, String userName, int rating, String problem, String suggestion) {
        insertFeedbackRow(getWritableDatabase(), userId, userName, rating, problem, suggestion, System.currentTimeMillis());
    }

    public List<FeedbackItem> getAllFeedback() {
        List<FeedbackItem> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, user_id, user_name, rating, problem, suggestion, created_at FROM feedback ORDER BY created_at DESC",
                null);
        while (c.moveToNext()) {
            FeedbackItem f = new FeedbackItem();
            f.id = c.getLong(0);
            f.userId = c.getLong(1);
            f.userName = c.getString(2);
            f.rating = c.getInt(3);
            f.problem = c.getString(4);
            f.suggestion = c.getString(5);
            f.createdAt = c.getLong(6);
            list.add(f);
        }
        c.close();
        return list;
    }

    public void saveContactMessage(String name, String email, String subject, String message) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("email", email);
        cv.put("subject", subject);
        cv.put("message", message);
        cv.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insert("contacts", null, cv);
    }

    // ==================== EXPENSE LOGGER ====================

    public void addExpense(long userId, int amount, String category, String note, String dateLabel) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("amount", amount);
        cv.put("category", category);
        cv.put("note", note);
        cv.put("date_label", dateLabel);
        getWritableDatabase().insert("expenses", null, cv);
    }

    public List<ExpenseLog> getExpenses(long userId) {
        List<ExpenseLog> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, amount, category, note, date_label FROM expenses WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            ExpenseLog e = new ExpenseLog();
            e.id = c.getLong(0);
            e.amount = c.getInt(1);
            e.category = c.getString(2);
            e.note = c.getString(3);
            e.dateLabel = c.getString(4);
            list.add(e);
        }
        c.close();
        return list;
    }

    public void deleteExpense(long expenseId) {
        getWritableDatabase().delete("expenses", "id=?", new String[]{String.valueOf(expenseId)});
    }

    public void clearExpenses(long userId) {
        getWritableDatabase().delete("expenses", "user_id=?", new String[]{String.valueOf(userId)});
    }
}
