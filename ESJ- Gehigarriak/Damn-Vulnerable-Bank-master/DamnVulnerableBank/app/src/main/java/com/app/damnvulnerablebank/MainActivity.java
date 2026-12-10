package com.app.damnvulnerablebank;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;

public class MainActivity extends AppCompatActivity {
    private EditText apiInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_banklogin);
        if (RootUtil.isDeviceRooted() || new FridaCheckJNI().fridaCheck() == 1) {
            Toast.makeText(this, "Device integrity check failed.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        getSharedPreferences("jwt", MODE_PRIVATE).edit().clear().apply();
        if (BankApi.base(this) != null && Session.token(this) != null) {
            startActivity(new Intent(this, Dashboard.class));
            finish();
            return;
        }

        apiInput = findViewById(R.id.apiurl);
        String saved = BankApi.base(this);
        if (saved != null) apiInput.setText(saved);
        else if (BuildConfig.DEBUG) apiInput.setText(BankApi.LOCAL_URL);
    }

    public void loginPage(View view) {
        if (saveAddress() != null) startActivity(new Intent(this, BankLogin.class));
    }

    public void signupPage(View view) {
        if (saveAddress() != null) startActivity(new Intent(this, RegisterBank.class));
    }

    private String saveAddress() {
        String address = BankApi.normalize(apiInput.getText().toString());
        if (address == null) {
            apiInput.setError(BuildConfig.DEBUG ? "Use HTTPS or the local emulator API." : "Enter an HTTPS server URL.");
            return null;
        }
        if (!address.equals(BankApi.base(this))) Session.clear(this);
        getSharedPreferences("apiurl", MODE_PRIVATE).edit().putString("apiurl", address).apply();
        return address;
    }

    public void healthCheck(View view) {
        String address = saveAddress();
        if (address == null) return;
        Button button = (Button) view;
        button.setEnabled(false);
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, address + "/api/health/check", null,
                response -> setHealth(button, BankApi.code(response) == 200),
                error -> setHealth(button, false));
        request.setShouldCache(false);
        BankApi.queue(this).add(request);
    }

    private void setHealth(Button button, boolean up) {
        button.setEnabled(true);
        button.setText(up ? "API is up" : "API is down");
        button.setTextColor(up ? Color.GREEN : Color.RED);
    }
}
