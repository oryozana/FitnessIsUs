package com.example.fitnessisus;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Locale;

public class LoginFragment extends Fragment implements View.OnClickListener {

    private EditText etGetUsernameLoginInfo, etGetPasswordLoginInfo;
    private LinearLayout linearLayout, loginLoadingLinearLayout;
    private CheckBox cbRememberLoggedUserInLocalDatabase;
    private TextView tvForgotPassword;
    private Button btLogin;

    private FileAndDatabaseHelper fileAndDatabaseHelper;
    private FirebaseAuth firebaseAuth;
    private Intent me;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        me = requireActivity().getIntent();
        firebaseAuth = FirebaseAuth.getInstance();
        fileAndDatabaseHelper = new FileAndDatabaseHelper(getActivity(), me);

        loginLoadingLinearLayout = view.findViewById(R.id.loginLoadingLinearLayout);
        linearLayout = view.findViewById(R.id.loginLinearLayout);

        etGetUsernameLoginInfo = view.findViewById(R.id.etGetUsernameLoginInfo);
        etGetPasswordLoginInfo = view.findViewById(R.id.etGetPasswordLoginInfo);

        tvForgotPassword = view.findViewById(R.id.tvForgotPassword);
        tvForgotPassword.setOnClickListener(this);

        btLogin = view.findViewById(R.id.btLogin);
        btLogin.setOnClickListener(this);

        cbRememberLoggedUserInLocalDatabase = view.findViewById(R.id.cbRememberLoggedUserInLocalDatabase);

        if (fileAndDatabaseHelper.hasPrimaryUser()) {
            etGetUsernameLoginInfo.setText(fileAndDatabaseHelper.getPrimaryUsername());
            cbRememberLoggedUserInLocalDatabase.setChecked(true);
        }
    }

    private void setLoading(boolean loading) {
        if (loginLoadingLinearLayout == null || linearLayout == null)
            return;
        loginLoadingLinearLayout.setVisibility(loading ? View.VISIBLE : View.GONE);
        linearLayout.setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private void loginWithFirebaseAuth(String rawIdentifier, String enteredPassword) {
        String identifier = rawIdentifier.trim();
        if (identifier.isEmpty() || enteredPassword.isEmpty()) {
            Toast.makeText(getActivity(), "Please enter your username/email and password.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        if (Patterns.EMAIL_ADDRESS.matcher(identifier).matches()) {
            signInWithEmail(identifier.toLowerCase(Locale.ROOT), enteredPassword);
            return;
        }

        String usernameKey = User.normalizeUsernameKey(identifier);
        if (!isSafeFirebaseKey(usernameKey)) {
            setLoading(false);
            Toast.makeText(getActivity(), "Username or password incorrect.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference usernameRef = FirebaseDatabase.getInstance().getReference("usernames").child(usernameKey);
        usernameRef.get().addOnCompleteListener(task -> {
            if (!isAdded())
                return;

            if (task.isSuccessful() && task.getResult().exists()) {
                Object emailObj = task.getResult().child("email").getValue();
                String email = emailObj != null ? String.valueOf(emailObj).trim().toLowerCase(Locale.ROOT) : "";
                if (!email.isEmpty()) {
                    signInWithEmail(email, enteredPassword);
                    return;
                }
            }

            setLoading(false);
            if (!task.isSuccessful() && task.getException() instanceof FirebaseNetworkException) {
                Toast.makeText(getActivity(), "No internet connection.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getActivity(), "Username or password incorrect.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void signInWithEmail(String email, String password) {
        firebaseAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(authTask -> {
            if (!isAdded())
                return;

            if (!authTask.isSuccessful() || firebaseAuth.getCurrentUser() == null) {
                setLoading(false);
                if (authTask.getException() instanceof FirebaseNetworkException) {
                    Toast.makeText(getActivity(), "No internet connection.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getActivity(), "Username or password incorrect.", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            FirebaseUser fbUser = firebaseAuth.getCurrentUser();
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(fbUser.getUid());
            userRef.get().addOnCompleteListener(profileTask -> {
                if (!isAdded())
                    return;

                if (profileTask.isSuccessful() && profileTask.getResult().exists()) {
                    DataSnapshot dataSnapshot = profileTask.getResult();
                    User loggedInUser = new User(dataSnapshot);
                    User.setCurrentUser(loggedInUser);
                    loggedInUser.uploadUserDailyMenusIntoTemporaryFile(getActivity());

                    if (cbRememberLoggedUserInLocalDatabase.isChecked())
                        fileAndDatabaseHelper.setPrimaryUser(loggedInUser);
                    else
                        fileAndDatabaseHelper.removePrimaryUser();

                    me.setClass(requireActivity(), MainActivity.class);
                    me.putExtra("cameFromLogin", true);
                    startActivity(me);
                } else {
                    firebaseAuth.signOut();
                    Toast.makeText(getActivity(), "Account profile not found.", Toast.LENGTH_SHORT).show();
                }
                setLoading(false);
            });
        });
    }

    public void forgotPasswordAlertDialog() {
        View dialogView = LayoutInflater.from(getActivity()).inflate(R.layout.alert_dialog_forgot_password, null);

        LinearLayout forgotPasswordLinearLayout = dialogView.findViewById(R.id.forgotPasswordLinearLayout);
        EditText etGetUsernameForgot = dialogView.findViewById(R.id.etGetUsernameForgot);
        EditText etGetEmailForgot = dialogView.findViewById(R.id.etGetEmailForgot);
        Button btCancelAndExitForgot = dialogView.findViewById(R.id.btCancelAndExitForgot);
        Button btContinueForgot = dialogView.findViewById(R.id.btContinueForgot);
        LinearLayout loadingLinearLayout = dialogView.findViewById(R.id.loadingLinearLayout);

        btContinueForgot.setText("Send reset email");

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).setView(dialogView).create();

        btCancelAndExitForgot.setOnClickListener(v -> dialog.cancel());

        btContinueForgot.setOnClickListener(v -> {
            String enteredUsername = etGetUsernameForgot.getText().toString().trim();
            String enteredEmail = etGetEmailForgot.getText().toString().trim().toLowerCase(Locale.ROOT);

            if (enteredEmail.isEmpty() && enteredUsername.isEmpty()) {
                Toast.makeText(getActivity(), "Enter your email or username.", Toast.LENGTH_SHORT).show();
                return;
            }

            forgotPasswordLinearLayout.setVisibility(View.GONE);
            loadingLinearLayout.setVisibility(View.VISIBLE);

            if (!enteredEmail.isEmpty()) {
                if (!Patterns.EMAIL_ADDRESS.matcher(enteredEmail).matches()) {
                    loadingLinearLayout.setVisibility(View.GONE);
                    forgotPasswordLinearLayout.setVisibility(View.VISIBLE);
                    Toast.makeText(getActivity(), "Please enter a valid email address.", Toast.LENGTH_SHORT).show();
                    return;
                }
                sendResetEmail(enteredEmail, dialog, forgotPasswordLinearLayout, loadingLinearLayout);
                return;
            }

            String usernameKey = User.normalizeUsernameKey(enteredUsername);
            if (!isSafeFirebaseKey(usernameKey)) {
                loadingLinearLayout.setVisibility(View.GONE);
                forgotPasswordLinearLayout.setVisibility(View.VISIBLE);
                Toast.makeText(getActivity(), "If an account exists, a password reset link has been sent.", Toast.LENGTH_LONG).show();
                dialog.dismiss();
                return;
            }

            FirebaseDatabase.getInstance().getReference("usernames").child(usernameKey).get()
                    .addOnCompleteListener(task -> {
                        if (!isAdded())
                            return;
                        if (task.isSuccessful() && task.getResult().exists()) {
                            Object emailObj = task.getResult().child("email").getValue();
                            String resolvedEmail = emailObj != null ? String.valueOf(emailObj).trim().toLowerCase(Locale.ROOT) : "";
                            if (!resolvedEmail.isEmpty()) {
                                sendResetEmail(resolvedEmail, dialog, forgotPasswordLinearLayout, loadingLinearLayout);
                                return;
                            }
                        }
                        Toast.makeText(getActivity(), "If an account exists, a password reset link has been sent.", Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    private void sendResetEmail(String email, AlertDialog dialog, LinearLayout formLayout, LinearLayout loadingLayout) {
        firebaseAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            if (!isAdded())
                return;
            if (!task.isSuccessful() && task.getException() instanceof FirebaseNetworkException) {
                loadingLayout.setVisibility(View.GONE);
                formLayout.setVisibility(View.VISIBLE);
                Toast.makeText(getActivity(), "No internet connection.", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(getActivity(), "If an account exists for that email, a password reset link has been sent.", Toast.LENGTH_LONG).show();
            dialog.dismiss();
        });
    }

    private boolean isSafeFirebaseKey(String key) {
        return !key.isEmpty()
                && !key.startsWith("_")
                && !key.contains(".")
                && !key.contains("#")
                && !key.contains("$")
                && !key.contains("[")
                && !key.contains("]")
                && !key.contains("/");
    }

    @Override
    public void onClick(View v) {
        int viewId = v.getId();

        if (viewId == btLogin.getId()) {
            loginWithFirebaseAuth(
                    etGetUsernameLoginInfo.getText().toString(),
                    etGetPasswordLoginInfo.getText().toString()
            );
        }

        if (viewId == tvForgotPassword.getId())
            forgotPasswordAlertDialog();
    }
}
