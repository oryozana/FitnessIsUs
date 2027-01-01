package com.example.fitnessisus;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public final class AuthSessionHelper {

    private AuthSessionHelper() {
    }

    public static void verifySession(Context context, Runnable onValid) {
        verifySession(context, onValid, null);
    }

    public static void verifySession(Context context, Runnable onValid, Runnable onNetworkError) {
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser == null) {
            forceLogout(context);
            return;
        }

        fbUser.getIdToken(true).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (onValid != null)
                    onValid.run();
                return;
            }

            Exception e = task.getException();
            if (e instanceof FirebaseAuthInvalidUserException
                    || e instanceof FirebaseAuthInvalidCredentialsException) {
                forceLogout(context);
            } else if (onNetworkError != null) {
                onNetworkError.run();
            }
        });
    }

    private static void forceLogout(Context context) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (User.getCurrentUser() == null && FirebaseAuth.getInstance().getCurrentUser() == null)
                return;

            FirebaseAuth.getInstance().signOut();
            new FileAndDatabaseHelper(context).removePrimaryUser();
            DailyMenu.restartDailyMenusFile(context);
            DailyMenu.setTodayMenu(null);
            User.setCurrentUser(null);

            Toast.makeText(context, "Password has changed from another device. Please log in again.", Toast.LENGTH_LONG).show();

            Intent loginIntent = new Intent(context, LoginAndRegister.class);
            loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            context.startActivity(loginIntent);
        });
    }
}
