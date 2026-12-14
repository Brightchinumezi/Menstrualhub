package com.bright.menstrualhub;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Base64;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AuthManager {
    private static final String PREFS = "menstrual_hub_session";
    private static final String USER_ID = "user_id";
    private final Context context;

    public interface AuthCallback {
        void onSuccess(long userId);
        void onError(String message);
    }

    public AuthManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public void register(String name, String email, String password, AuthCallback callback) {
        email = email.trim().toLowerCase(java.util.Locale.ROOT);
        if (name.trim().isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            callback.onError("Enter a valid name and email.");
            return;
        }
        if (password.length() < 8) {
            callback.onError("Password must be at least 8 characters.");
            return;
        }

        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {
                        FirebaseUser user = result.getUser();
                        String uid = user == null ? null : user.getUid();
                        long id = saveLocalUser(uid, name.trim(), email, null, null);
                        if (id <= 0 && uid != null) id = findUserByUid(uid);
                        if (id > 0) {
                            setSession(id);
                            callback.onSuccess(id);
                        } else {
                            callback.onError("Unable to save the local account.");
                        }
                    })
                    .addOnFailureListener(e -> callback.onError(firebaseMessage(e.getMessage())));
        } catch (IllegalStateException e) {
            registerLocally(name, email, password, callback);
        }
    }

    public void login(String email, String password, AuthCallback callback) {
        email = email.trim().toLowerCase(java.util.Locale.ROOT);
        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {
                        FirebaseUser user = result.getUser();
                        long id = ensureFirebaseUser(user, email);
                        setSession(id);
                        callback.onSuccess(id);
                    })
                    .addOnFailureListener(e -> callback.onError("Email or password is incorrect."));
        } catch (IllegalStateException e) {
            loginLocally(email, password, callback);
        }
    }

    public void logout() {
        try {
            FirebaseAuth.getInstance().signOut();
        } catch (IllegalStateException ignored) {
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(USER_ID).apply();
    }

    public long getSessionUserId() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(USER_ID, -1);
    }

    private void setSession(long id) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(USER_ID, id).apply();
    }

    private void registerLocally(String name, String email, String password, AuthCallback callback) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String hash = pbkdf(password, salt);
        long id = saveLocalUser(null, name.trim(), email,
                hash, Base64.encodeToString(salt, Base64.NO_WRAP));
        if (id > 0) {
            setSession(id);
            callback.onSuccess(id);
        } else {
            callback.onError("An account with this email already exists.");
        }
    }

    private void loginLocally(String email, String password, AuthCallback callback) {
        SQLiteDatabase db = new DatabaseHelper(context).getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id,password_hash,password_salt FROM users WHERE email=?",
                new String[]{email})) {
            if (c.moveToFirst()) {
                String storedHash = c.getString(1);
                String storedSalt = c.getString(2);
                if (storedHash != null && storedSalt != null) {
                    byte[] salt = Base64.decode(storedSalt, Base64.NO_WRAP);
                    if (constantEquals(storedHash, pbkdf(password, salt))) {
                        long id = c.getLong(0);
                        setSession(id);
                        callback.onSuccess(id);
                        return;
                    }
                }
            }
        }
        callback.onError("Email or password is incorrect.");
    }

    private long ensureFirebaseUser(FirebaseUser user, String email) {
        if (user == null) return -1;
        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM users WHERE uid=?", new String[]{user.getUid()})) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        String name = user.getDisplayName();
        if (name == null || name.isEmpty()) name = email.split("@")[0];
        return saveLocalUser(user.getUid(), name, email, null, null);
    }

    private long saveLocalUser(String uid, String name, String email, String hash, String salt) {
        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("uid", uid);
        values.put("name", name);
        values.put("email", email);
        values.put("password_hash", hash);
        values.put("password_salt", salt);
        try {
            return db.insertOrThrow("users", null, values);
        } catch (Exception e) {
            return -1;
        }
    }

    private long findUserByUid(String uid) {
        SQLiteDatabase db = new DatabaseHelper(context).getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM users WHERE uid=?", new String[]{uid})) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }

    private String pbkdf(String password, byte[] salt) {
        try {
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 12000, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to secure password", e);
        }
    }

    private boolean constantEquals(String a, String b) {
        byte[] aa = a.getBytes();
        byte[] bb = b.getBytes();
        if (aa.length != bb.length) return false;
        int result = 0;
        for (int i = 0; i < aa.length; i++) result |= aa[i] ^ bb[i];
        Arrays.fill(aa, (byte) 0);
        Arrays.fill(bb, (byte) 0);
        return result == 0;
    }

    private String firebaseMessage(String message) {
        if (message == null) return "Unable to create account.";
        if (message.toLowerCase().contains("already")) return "An account with this email already exists.";
        if (message.toLowerCase().contains("network")) return "Check your internet connection.";
        return "Unable to create account.";
    }
}
