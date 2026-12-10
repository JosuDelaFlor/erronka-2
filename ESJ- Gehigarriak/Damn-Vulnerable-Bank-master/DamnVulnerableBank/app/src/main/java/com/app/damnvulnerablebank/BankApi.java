package com.app.damnvulnerablebank;

import android.content.Context;
import android.widget.Toast;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.HurlStack;
import com.android.volley.toolbox.Volley;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import org.json.JSONObject;

final class BankApi {
    static final String LOCAL_URL = "http://10.0.2.2:3000";
    private static RequestQueue queue;

    private BankApi() {}

    static synchronized RequestQueue queue(Context context) {
        if (queue == null) {
            queue = Volley.newRequestQueue(context.getApplicationContext(), new HurlStack() {
                @Override
                protected HttpURLConnection createConnection(URL url) throws IOException {
                    HttpURLConnection connection = super.createConnection(url);
                    connection.setInstanceFollowRedirects(false);
                    return connection;
                }
            });
        }
        return queue;
    }

    static String normalize(String value) {
        if (value == null) return null;
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost();
            if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getPort() > 65535
                    || (!uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))) return null;
            boolean local = "10.0.2.2".equals(host) || "127.0.0.1".equals(host) || "localhost".equals(host);
            boolean valid = "https".equalsIgnoreCase(uri.getScheme())
                    || (BuildConfig.DEBUG && local && "http".equalsIgnoreCase(uri.getScheme()));
            return valid ? uri.getScheme() + "://" + uri.getRawAuthority() : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    static String base(Context context) {
        return normalize(context.getSharedPreferences("apiurl", Context.MODE_PRIVATE).getString("apiurl", null));
    }

    static Map<String, String> headers(Context context) {
        String token = Session.token(context);
        return token == null ? Collections.emptyMap() : Collections.singletonMap("Authorization", "Bearer " + token);
    }

    static int code(JSONObject response) {
        JSONObject status = response.optJSONObject("status");
        return status == null ? 0 : status.optInt("code");
    }

    static void showResult(Context context, JSONObject response, String fallback) {
        JSONObject data = response.optJSONObject("data");
        Toast.makeText(context, data == null ? fallback : data.optString("message", fallback), Toast.LENGTH_LONG).show();
    }

    static void showError(Context context, VolleyError error) {
        if (error.networkResponse != null) {
            try {
                JSONObject response = new JSONObject(new String(error.networkResponse.data, StandardCharsets.UTF_8));
                showResult(context, response, "The request failed.");
                return;
            } catch (org.json.JSONException ignored) {
                // A proxy can return a non-JSON error.
            }
        }
        Toast.makeText(context, "Could not reach the bank API.", Toast.LENGTH_LONG).show();
    }
}
