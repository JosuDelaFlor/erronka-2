package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import java.util.Map;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

public class SendMoney extends AppCompatActivity {
    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    private String pendingId;
    private int pendingRecipient;
    private int pendingAmount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sendmoney);
        if (savedInstanceState != null) {
            pendingId = savedInstanceState.getString("requestId");
            pendingRecipient = savedInstanceState.getInt("recipient");
            pendingAmount = savedInstanceState.getInt("amount");
        }
        EditText account = findViewById(R.id.edact);
        String recipient = getIntent().getStringExtra("beneficiary_account_number");
        if (recipient != null) account.setText(recipient);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("requestId", pendingId);
        state.putInt("recipient", pendingRecipient);
        state.putInt("amount", pendingAmount);
        super.onSaveInstanceState(state);
    }

    private Integer positiveInteger(int field) {
        EditText input = findViewById(field);
        try {
            int value = Integer.parseInt(input.getText().toString().trim());
            if (value > 0) return value;
        } catch (NumberFormatException ignored) { }
        input.setError("Enter a positive whole number.");
        return null;
    }

    public void Biometrics(View view) {
        Integer recipient = positiveInteger(R.id.edact);
        Integer amount = positiveInteger(R.id.edamt);
        if (recipient == null || amount == null) return;
        if (Session.token(this) == null) {
            Toast.makeText(this, "Sign in again.", Toast.LENGTH_LONG).show();
            return;
        }
        boolean canAuthenticate = android.os.Build.VERSION.SDK_INT >= 30
                && BiometricManager.from(this).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS;
        if (!canAuthenticate) {
            confirmPassword(view, recipient, amount);
            return;
        }
        BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        confirmPassword(view, recipient, amount);
                    }
                });
        prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm transfer")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build());
    }

    private void confirmPassword(View button, int recipient, int amount) {
        EditText password = new EditText(this);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("Bank password");
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Confirm " + amount + " to account " + recipient)
                .setView(password)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Transfer", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String secret = password.getText().toString();
            if (secret.isEmpty()) {
                password.setError("Enter your bank password.");
                return;
            }
            password.getText().clear();
            dialog.dismiss();
            submit(button, recipient, amount, secret);
        });
    }

    private void submit(View button, int recipient, int amount, String password) {
        if (pendingId == null || pendingRecipient != recipient || pendingAmount != amount) {
            pendingId = UUID.randomUUID().toString();
            pendingRecipient = recipient;
            pendingAmount = amount;
        }
        JSONObject data = new JSONObject();
        try {
            data.put("to_account", recipient);
            data.put("amount", amount);
            data.put("password", password);
            data.put("request_id", pendingId);
        } catch (JSONException e) {
            Toast.makeText(this, "Invalid transfer details.", Toast.LENGTH_LONG).show();
            return;
        }
        button.setEnabled(false);
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, BankApi.base(this) + "/api/balance/transfer", data,
                response -> {
                    button.setEnabled(true);
                    if (BankApi.code(response) == 200) {
                        pendingId = null;
                        ((EditText) findViewById(R.id.edamt)).getText().clear();
                    }
                    BankApi.showResult(this, response, "Could not confirm the transfer.");
                },
                error -> {
                    button.setEnabled(true);
                    BankApi.showError(this, error);
                }) {
            @Override
            public Map<String, String> getHeaders() {
                return BankApi.headers(SendMoney.this);
            }
        };
        request.setShouldCache(false);
        request.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1));
        BankApi.queue(this).add(request);
    }
}
