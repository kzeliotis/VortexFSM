package dc.gtest.vortex.api;

import android.os.AsyncTask;
import android.os.Bundle;

import dc.gtest.vortex.support.MyLogs;
import dc.gtest.vortex.support.MyPrefs;

import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_BODY;
import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_CODE;
import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_MESSAGE;
import static dc.gtest.vortex.support.MyPrefs.PREF_BASE_HOST_URL;

/**
 * Εντολή #71207 (Φάση 4): δείχνει η οθόνη εισόδου «Σύνδεση με Microsoft»; Μόνο όταν ο WCF του πελάτη απαντά {@code true}.
 * Σφάλμα, χωρίς host ή παλιός WCF χωρίς τη μέθοδο (404) → κρυφό.
 */
public class GetIsMicrosoftSignInOffered extends AsyncTask<Void, Void, Boolean> {

    public interface Listener {
        /** UI thread. */
        void onResult(boolean offered);
    }

    private final Listener listener;
    private String apiUrl;
    private String baseHostUrl;
    private int responseCode;
    private String responseMessage;
    private String responseBody;

    public GetIsMicrosoftSignInOffered(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected Boolean doInBackground(Void... params) {

        baseHostUrl = MyPrefs.getString(PREF_BASE_HOST_URL, "");
        if (baseHostUrl.isEmpty()) {
            return false;
        }
        apiUrl = baseHostUrl + "/Vortex.svc/IsMicrosoftSignInOffered";

        try {
            Bundle bundle = MyApi.get(apiUrl, null);

            responseCode = bundle.getInt(MY_API_RESPONSE_CODE);
            responseMessage = bundle.getString(MY_API_RESPONSE_MESSAGE);
            responseBody = bundle.getString(MY_API_RESPONSE_BODY);

        } catch (Exception e) {
            e.printStackTrace();
        }

        return responseCode == 200 && responseBody != null && responseBody.trim().equals("true");
    }

    @Override
    protected void onPostExecute(Boolean offered) {
        if (apiUrl != null) {
            MyLogs.showFullLog("myLogs: " + this.getClass().getSimpleName(), apiUrl, "No body for GET request.", responseCode, responseMessage, responseBody);
        }

        // the host may have changed while this call was running: the call for the new host answers for it
        boolean sameHost = baseHostUrl != null && baseHostUrl.equals(MyPrefs.getString(PREF_BASE_HOST_URL, ""));
        if (listener != null && sameHost) {
            listener.onResult(Boolean.TRUE.equals(offered));
        }
    }
}
