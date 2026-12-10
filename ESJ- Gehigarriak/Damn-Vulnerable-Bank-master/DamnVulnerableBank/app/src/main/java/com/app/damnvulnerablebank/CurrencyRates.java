package com.app.damnvulnerablebank;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class CurrencyRates extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.xe.com/")));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No browser is available.", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
