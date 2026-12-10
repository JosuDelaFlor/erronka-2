package com.app.damnvulnerablebank;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;


import org.json.JSONException;
import org.json.JSONObject;

public class RegisterBank extends AppCompatActivity {


    public void backToMain(View view){
        Intent intent =new Intent(RegisterBank.this, MainActivity.class);
        startActivity(intent);
    }
    public void register(View view)
    {
        EditText inputEmail=findViewById(R.id.signupemail_editText);
        EditText inputPassword=findViewById(R.id.signup_password_editText);

        String email = inputEmail.getText().toString().trim();
        String password = inputPassword.getText().toString();
        final String url = BankApi.base(this);
        String endpoint = "/api/user/register";
        String finalUrl = url + endpoint;

        final RequestQueue requestQueue = BankApi.queue(getApplicationContext());
        JSONObject requestData = new JSONObject();
        try {
            //input your API parameters
            requestData.put("username", email);
            requestData.put("password", password);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        // Enter the correct url for your api service site
        final JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.POST, finalUrl, requestData,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        BankApi.showResult(RegisterBank.this, response, "Could not register.");
                        if (BankApi.code(response) == 200) {
                            startActivity(new Intent(RegisterBank.this, BankLogin.class));
                            finish();
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Toast.makeText(getApplicationContext(), "You did something wrong", Toast.LENGTH_SHORT).show();
            }
        });
        requestQueue.add(jsonObjectRequest);




    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);
    }

}