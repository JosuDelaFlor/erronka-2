package com.app.damnvulnerablebank;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.NetworkResponse;
import com.android.volley.ParseError;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.IOException;
import java.io.OutputStream;

public class GetTransactions extends AppCompatActivity {
    private byte[] downloadedPdf;
    private final ActivityResultLauncher<String> savePdf = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/pdf"), uri -> {
                byte[] pdf = downloadedPdf;
                downloadedPdf = null;
                if (uri == null || pdf == null) return;
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new IOException("Unable to open destination");
                    output.write(pdf);
                    Toast.makeText(this, "PDF saved.", Toast.LENGTH_SHORT).show();
                } catch (IOException e) {
                    Toast.makeText(this, "The PDF could not be saved.", Toast.LENGTH_LONG).show();
                }
            });

    public void downloadPdf(View view) {
        view.setEnabled(false);
        Request<byte[]> request = new Request<byte[]>(Request.Method.POST,
                BankApi.base(this) + "/api/transactions/download", error -> {
                    view.setEnabled(true);
                    BankApi.showError(this, error);
                }) {
            @Override
            public Map<String, String> getHeaders() {
                return BankApi.headers(GetTransactions.this);
            }

            @Override
            protected Response<byte[]> parseNetworkResponse(NetworkResponse response) {
                byte[] data = response.data;
                if (data.length < 5 || data[0] != '%' || data[1] != 'P'
                        || data[2] != 'D' || data[3] != 'F' || data[4] != '-') {
                    return Response.error(new ParseError(response));
                }
                return Response.success(data, null);
            }

            @Override
            protected void deliverResponse(byte[] pdf) {
                view.setEnabled(true);
                downloadedPdf = pdf;
                savePdf.launch("transactions.pdf");
            }
        };
        request.setShouldCache(false);
        BankApi.queue(this).add(request);
    }

        RecyclerView recyclerView;
        List<TransactionRecords> trecords;
        private TextView emptyView;


    Adapter adapter;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        recyclerView=findViewById(R.id.transt);
        trecords=new ArrayList<>();
        emptyView = findViewById(R.id.empty_view);
        extractRecords();

    }

    private void extractRecords() {
        final String url = BankApi.base(this);
        String endpoint="/api/transactions/view";
        final String finalurl = url + endpoint;
        RequestQueue queue = BankApi.queue(this);
        JsonObjectRequest jsonArrayRequest = new JsonObjectRequest(Request.Method.POST, finalurl, null,
                new Response.Listener<JSONObject>() {
            @Override
            public void onResponse(JSONObject response) {

                    try {

                        JSONObject decryptedResponse = response;

                        // Check for error message
                        if(decryptedResponse.getJSONObject("status").getInt("code") != 200) {
                            Toast.makeText(getApplicationContext(), "Error: " + decryptedResponse.getJSONObject("data").getString("message"), Toast.LENGTH_SHORT).show();
                            return;
                            // This is buggy. Need to call Login activity again if incorrect credentials are given
                        }

                        JSONArray jsonArray = decryptedResponse.getJSONArray("data");
                        for(int i = 0; i < jsonArray.length(); i++) {


                            JSONObject transrecobject = jsonArray.getJSONObject(i);
                            TransactionRecords trecorder = new TransactionRecords();
                            trecorder.setFromaccnt(transrecobject.getString("from_account").toString());
                            trecorder.setToaccnt(transrecobject.getString("to_account").toString());
                            trecorder.setAmount(transrecobject.getString("amount").toString());
                            trecords.add(trecorder);
                        }

                    } catch (JSONException e) {
                        e.printStackTrace();
                    }

                recyclerView.setLayoutManager(new LinearLayoutManager(getApplicationContext()));
                adapter=new Adapter(getApplicationContext(),trecords);
                recyclerView.setAdapter(adapter);
                Integer count=adapter.getItemCount();
                if (count == 0) {
                    recyclerView.setVisibility(View.GONE);
                    emptyView.setVisibility(View.VISIBLE);
                }
                else {
                    recyclerView.setVisibility(View.VISIBLE);
                    emptyView.setVisibility(View.GONE);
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
                final String retrivedToken = Session.token(GetTransactions.this);
                HashMap headers=new HashMap();
                headers.put("Authorization","Bearer "+retrivedToken);
                return headers;
        }};

        queue.add(jsonArrayRequest);

    }
}
