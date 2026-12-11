package com.app.damnvulnerablebank;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class ResetPassword extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passreset);
    }

    public void resetPassword(View view) {
        EditText oldPass = findViewById(R.id.oldlogin_password_editText);
        EditText newPass = findViewById(R.id.newlogin_password_editText);
        EditText newPassConfirm = findViewById(R.id.new1login_password_editText);
        final String oldPassword = oldPass.getText().toString();
        final String newPassword = newPass.getText().toString();
        final String newpasswordConfirm = newPassConfirm.getText().toString();

        if (!newPassword.equals(newpasswordConfirm)) {
            Toast.makeText(getApplicationContext(), "Something Entered Password is Different", Toast.LENGTH_SHORT).show();
        }

        else{
        final String url = BankApi.base(this);
        String endpoint = "/api/user/change-password";
        String finalurl = url + endpoint;

        final RequestQueue requestQueue = BankApi.queue(getApplicationContext());
        JSONObject requestData = new JSONObject();
        try {
            //input your API parameters
            requestData.put("password", oldPassword);
            requestData.put("new_password", newPassword);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        // Enter the correct url for your api service site
        final JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.POST, finalurl, requestData,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {

                        BankApi.showResult(ResetPassword.this, response, "Could not change the password.");
                        if (BankApi.code(response) == 200) {
                            Session.clear(ResetPassword.this);
                            startActivity(new Intent(ResetPassword.this, BankLogin.class)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Toast.makeText(getApplicationContext(), "Something went wrong", Toast.LENGTH_SHORT).show();
            }
        }){
            @Override
            public Map getHeaders() throws AuthFailureError {
                final String retrivedToken = Session.token(ResetPassword.this);
                HashMap headers=new HashMap();
                headers.put("Authorization","Bearer " + retrivedToken);
                return headers;
            }};

        requestQueue.add(jsonObjectRequest);

    }
    }
}