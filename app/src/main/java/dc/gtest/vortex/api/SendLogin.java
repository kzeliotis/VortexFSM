package dc.gtest.vortex.api;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import dc.gtest.vortex.R;
import dc.gtest.vortex.activities.AssignmentsActivity;
import dc.gtest.vortex.activities.LoginActivity;
import dc.gtest.vortex.application.MyApplication;
import dc.gtest.vortex.support.CalendarView;
import dc.gtest.vortex.support.MicrosoftSignIn;
import dc.gtest.vortex.support.MyLocalization;
import dc.gtest.vortex.support.MyDialogs;
import dc.gtest.vortex.support.MyJsonParser;
import dc.gtest.vortex.support.MyLogs;
import dc.gtest.vortex.support.MyPrefs;
import dc.gtest.vortex.support.MySynchronize;
import dc.gtest.vortex.support.MyUtils;

import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_BODY;
import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_CODE;
import static dc.gtest.vortex.api.MyApi.MY_API_RESPONSE_MESSAGE;
import static dc.gtest.vortex.support.MyGlobals.CALENDAR_EVENTS;
import static dc.gtest.vortex.support.MyGlobals.KEY_AFTER_LOGIN;
import static dc.gtest.vortex.support.MyGlobals.KEY_DOWNLOAD_ALL_DATA;
import static dc.gtest.vortex.support.MyLocalization.localized_login_failed;
import static dc.gtest.vortex.support.MyLocalization.localized_user_is_inactive;
import static dc.gtest.vortex.support.MyLocalization.localized_wrong_credentials;
import static dc.gtest.vortex.support.MyPrefs.PREF_AES_KEY;
import static dc.gtest.vortex.support.MyPrefs.PREF_BASE_HOST_URL;
import static dc.gtest.vortex.support.MyPrefs.PREF_DATA_ASSIGNMENTS;
import static dc.gtest.vortex.support.MyPrefs.PREF_DEV_LOGIN;
import static dc.gtest.vortex.support.MyPrefs.PREF_KEY_IS_LOGGED_IN;
import static dc.gtest.vortex.support.MyPrefs.PREF_LOGIN_METHOD;
import static dc.gtest.vortex.support.MyPrefs.PREF_USERID;
import static dc.gtest.vortex.support.MyPrefs.PREF_USER_GOOGLE_ID;
import static dc.gtest.vortex.support.MyPrefs.PREF_USER_NAME;

import static dc.gtest.vortex.support.MyPrefs.PREF_WAREHOUSEID;

import androidx.appcompat.app.AppCompatActivity;

public class SendLogin extends AsyncTask<String, Void, String > {

    @SuppressLint("StaticFieldLeak")
    private final Context ctx;
    private final boolean reSync;
    private final boolean downloadAllData;

    @SuppressLint("StaticFieldLeak")
    private ProgressBar mProgressBar;

    private String username;
    private String password;
    private String postBody;
    private String apiUrl;
    private String responseMessage;
    private String responseBody;

    private int responseCode;

    // login-security (package 4): the Google id_token of THIS sign-in only (LoginActivity.handleGoogleCredential).
    // Sent once as "GoogleIdToken" so the customer's WCF can verify it and bind the GoogleId; never stored, never logged.
    private String googleIdToken;

    // Εντολή #71207: the Microsoft id_token of THIS interactive sign-in (LoginActivity) or, on a re-login of a Microsoft user, a new
    // one from MicrosoftSignIn.acquireFreshIdTokenBlocking. Sent once as "MicrosoftIdToken" with Msg "1"; never stored, never logged.
    private String microsoftIdToken;
    private boolean microsoftLogin;
    // re-login only: Microsoft or the network was not available, so no call was made and the user stays signed in (offline)
    private boolean microsoftUnavailable;
    private boolean googleLogin;

    public SendLogin(Context ctx, boolean ReSync, boolean downloadAllData) {
        this.ctx = ctx;
        this.reSync = ReSync;
        this.downloadAllData = downloadAllData;
    }

    public SendLogin withGoogleIdToken(String idToken) {
        this.googleIdToken = idToken;
        return this;
    }

    public SendLogin withMicrosoftIdToken(String idToken) {
        this.microsoftIdToken = idToken;
        return this;
    }

    @Override
    protected void onPreExecute() {
        mProgressBar = ((Activity) ctx).findViewById(R.id.progressBar);
        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected String doInBackground(String... params) {

        username = params[0];
        password = params[1];

        // Εντολή #71207: a Microsoft sign-in, or a re-login (start-up, sync) of a user who signed in with Microsoft
        microsoftLogin = (microsoftIdToken != null && !microsoftIdToken.isEmpty())
                || (reSync && MicrosoftSignIn.LOGIN_METHOD.equals(MyPrefs.getString(PREF_LOGIN_METHOD, "")));
        if (microsoftLogin) {
            if (microsoftIdToken == null || microsoftIdToken.isEmpty()) {
                MicrosoftSignIn.SilentResult silent = MicrosoftSignIn.acquireFreshIdTokenBlocking(ctx);
                if (silent.status == MicrosoftSignIn.SilentStatus.UNAVAILABLE) {
                    microsoftUnavailable = true;
                    return null;
                }
                if (silent.status != MicrosoftSignIn.SilentStatus.OK) {
                    // Microsoft wants the user again: like wrong credentials, back to the login screen (audit NIT 5: and the
                    // method is forgotten, so the next start-up does not try Microsoft silently again)
                    MyPrefs.setString(PREF_LOGIN_METHOD, "");
                    return null;
                }
                microsoftIdToken = silent.idToken;
            }
            // the WCF takes the user from the token only
            username = "";
            password = "";
        }
        googleLogin = !microsoftLogin && !MyPrefs.getString(PREF_USER_GOOGLE_ID, "").isEmpty();

        if(!password.isEmpty()){
            MyPrefs.setString(PREF_USER_GOOGLE_ID, "");
        }
        //String googleId = params.length > 2 ? params[2] : "";

        String baseHostUrl = MyPrefs.getString(PREF_BASE_HOST_URL, "");
        //String apiUrl = baseHostUrl+ "/Vortex.svc/AuthenticateUserWithWarehouseId" + "?username=" + username + "&password=" + password;
        apiUrl = baseHostUrl+ "/Vortex.svc/GetUserAuthentication";
        String AES_KEY = MyPrefs.getString(PREF_AES_KEY, "");
        String encrypted = AES_KEY.length()>0 ? "1" : "0";

        postBody =
                "{\n" +
                        "  \"username\": \"" + username + "\",\n" +
                        "  \"password\": \"" + password + "\",\n" +
                        "  \"GoogleId\": \"" + MyPrefs.getString(PREF_USER_GOOGLE_ID, "") + "\",\n" +
                        (googleIdToken != null && !googleIdToken.isEmpty()
                                ? "  \"GoogleIdToken\": " + JSONObject.quote(googleIdToken) + ",\n"
                                : "") +
                        "  \"Encrypted\": \"" + encrypted + "\"\n" +
                        "}";
        if (microsoftLogin) {
            // Εντολή #71207: Msg "1" = a refusal comes back as [{UserId: 0, ErrorMessage}] (see onPostExecute)
            postBody =
                    "{\n" +
                            "  \"username\": \"\",\n" +
                            "  \"password\": \"\",\n" +
                            "  \"GoogleId\": \"\",\n" +
                            "  \"MicrosoftIdToken\": " + JSONObject.quote(microsoftIdToken) + ",\n" +
                            "  \"Msg\": \"1\",\n" +
                            "  \"Encrypted\": \"" + encrypted + "\"\n" +
                            "}";
        }
        googleIdToken = null; // used once, not kept
        microsoftIdToken = null; // used once, not kept


        try {
            Bundle bundle = MyApi.post(apiUrl, postBody, false, ctx);
            postBody = null; // it may hold an id_token

            responseCode = bundle.getInt(MY_API_RESPONSE_CODE);
            responseMessage = bundle.getString(MY_API_RESPONSE_MESSAGE);
            responseBody = bundle.getString(MY_API_RESPONSE_BODY);

        } catch (Exception e) {
            MyLogs.showFullLog("myLogs: " + this.getClass().getSimpleName(), apiUrl, "Login attempt user " + username, responseCode, e.getMessage(), responseBody);
            e.printStackTrace();
        }
        postBody = null; // also when the call threw

        //MyLogs.showFullLog("myLogs: " + this.getClass().getSimpleName(), apiUrl, "no body for get request", responseCode, responseMessage, responseBody);

        return responseBody;
    }


    @Override
    protected void onPostExecute(String responseBody) {

        MyLogs.showFullLog("myLogs: " + this.getClass().getSimpleName(), apiUrl, "Login user " + username, responseCode, responseMessage, responseBody);

        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.GONE);
        }

        if (microsoftUnavailable) {
            // Εντολή #71207: re-login of a Microsoft user while Microsoft (or the network) is not available: the user stays signed in,
            // offline, until the next sync, as when there is no network at all.
            Toast.makeText(MyApplication.getContext(), MyLocalization.localizedMicrosoftMessage(ctx, MICROSOFT_UNREACHABLE), Toast.LENGTH_LONG).show();
            return;
        }


        if (responseCode == 200 && responseBody != null && !responseBody.isEmpty() && !responseBody.equals("[]")) {

            MyPrefs.setBoolean(PREF_DEV_LOGIN, password.contains("|consult1ng"));

            try {
                JSONArray jArrayDataFromApi = new JSONArray(responseBody);

                if(jArrayDataFromApi.length() > 0) { //for (int i = 0; i < jArrayDataFromApi.length(); i++) {
                    JSONObject oneObject = jArrayDataFromApi.getJSONObject(0);

                    // Εντολή #71207: with Msg "1" a refused Microsoft sign-in is [{UserId: 0, ErrorMessage, IsActive: false}], so the
                    // first test is UserId > 0, not IsActive. The inactive user keeps the answer below. Password and Google skip this.
                    String microsoftUserName = "";
                    if (microsoftLogin) {
                        String errorMessage = MyJsonParser.getStringValue(oneObject, "ErrorMessage", "");
                        microsoftUserName = MyJsonParser.getStringValue(oneObject, "UserName", "");
                        boolean accepted = parseUserId(MyJsonParser.getStringValue(oneObject, "UserId", "0")) > 0 && !microsoftUserName.isEmpty();
                        if (!accepted && !errorMessage.equals(MICROSOFT_INACTIVE)) {
                            microsoftRefused(errorMessage);
                            return;
                        }
                        if (accepted) {
                            // GetAssignments sends the user name: the WCF's, set before the sync below starts
                            MyPrefs.setString(PREF_USER_NAME, microsoftUserName);
                        }
                    }

                    String IsActive = MyJsonParser.getStringValue(oneObject, "IsActive", "");
                    if (IsActive.equals("false")) {
                        //MyDialogs.showOK(ctx, localized_user_is_inactive);

                        if (reSync) {
                            Toast.makeText(MyApplication.getContext(), localized_user_is_inactive, Toast.LENGTH_LONG).show();
                            MyPrefs.setString(PREF_DATA_ASSIGNMENTS, "");
                            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
                            ((Activity) ctx).finishAffinity();

                            Intent intent = new Intent(ctx, LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            ctx.startActivity(intent);
                        } else {
                            MyDialogs.showOK(ctx, localized_user_is_inactive);
                            EditText etEmail = ((Activity) ctx).findViewById(R.id.etLoginUserLogin);
                            EditText etPass = ((Activity) ctx).findViewById(R.id.etLoginUserPassword);

                            etEmail.setText("");
                            etPass.setText("");

                            etEmail.setBackgroundResource(R.drawable.rounded_edittext_white);
                            etPass.setBackgroundResource(R.drawable.rounded_edittext_white);

                            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
                        }

                    } else {

                        new MySynchronize(ctx).mySynchronize(false);

                        GetAssignments getAssignments = new GetAssignments(ctx, downloadAllData);
                        getAssignments.execute();

                        if (!reSync){
                            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, true);
                            MyPrefs.setString(PREF_USER_NAME, microsoftLogin ? microsoftUserName : username);

                            // Εντολή #71207: how this user signed in, for the re-logins. A password / Google sign-in forgets the
                            // Microsoft account of an earlier Microsoft sign-in.
                            String previousMethod = MyPrefs.getString(PREF_LOGIN_METHOD, "");
                            MyPrefs.setString(PREF_LOGIN_METHOD, microsoftLogin ? MicrosoftSignIn.LOGIN_METHOD : googleLogin ? "google" : "password");
                            if (!microsoftLogin && MicrosoftSignIn.LOGIN_METHOD.equals(previousMethod)) {
                                MicrosoftSignIn.signOutInBackground(ctx);
                            }

                            String UserId = MyJsonParser.getStringValue(oneObject, "UserId", "0");
                            String WarehouseId = MyJsonParser.getStringValue(oneObject, "WarehouseId", "0");
                            //String googleId = MyJsonParser.getStringValue(oneObject, "GoogleId", "");

                            MyPrefs.setString(PREF_WAREHOUSEID, WarehouseId);
                            MyPrefs.setString(PREF_USERID, UserId);
                            //MyPrefs.setString(PREF_USER_GOOGLE_ID,googleId);

                            Intent intent = new Intent(ctx, AssignmentsActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            intent.putExtra(KEY_DOWNLOAD_ALL_DATA, true);
                            intent.putExtra(KEY_AFTER_LOGIN, true);
                            ctx.startActivity(intent);
                            ((Activity) ctx).finish();
                        }
                    }


                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        } else {

            if (reSync) {

                Toast.makeText(MyApplication.getContext(), localized_wrong_credentials, Toast.LENGTH_LONG).show();
                MyPrefs.setString(PREF_DATA_ASSIGNMENTS, "");
                MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
                ((Activity) ctx).finishAffinity();

                Intent intent = new Intent(ctx, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                ctx.startActivity(intent);

            } else {
                // Εντολή #71207: a Microsoft sign-in has no user name / password to check
                MyDialogs.showOK(ctx, microsoftLogin ? MyLocalization.localizedMicrosoftMessage(ctx, "") : localized_login_failed);

                EditText etEmail = ((Activity) ctx).findViewById(R.id.etLoginUserLogin);
                EditText etPass = ((Activity) ctx).findViewById(R.id.etLoginUserPassword);

                etEmail.setText("");
                etPass.setText("");

                etEmail.setBackgroundResource(R.drawable.rounded_edittext_white);
                etPass.setBackgroundResource(R.drawable.rounded_edittext_white);

                MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
            }


        }



//        if ( responseBody != null && responseBody.contains(";") ) {
//            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, true);
//            MyPrefs.setString(PREF_USER_NAME, username);
//            String WarehouseId = responseBody.split(";")[1];
//            WarehouseId = WarehouseId.replace("\"", "");
//            //WarehouseId = WarehouseId.substring(0, WarehouseId.length() - 1);
//
//
//           String UserId = "0";
//
//            if(responseBody.split(";").length > 2){
//                UserId = responseBody.split(";")[2];
//                UserId = UserId.replace("\"", "");
//            }
//
//            MyPrefs.setString(PREF_WAREHOUSEID, WarehouseId);
//            MyPrefs.setString(PREF_USERID, UserId);
//
//            Intent intent = new Intent(ctx, AssignmentsActivity.class);
//            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
//            intent.putExtra(KEY_DOWNLOAD_ALL_DATA, true);
//            ctx.startActivity(intent);
//            ((Activity)ctx).finish();
//        } else {
//
//            MyDialogs.showOK(ctx, localized_login_failed);
//
//            EditText etEmail = ((Activity) ctx).findViewById(R.id.etLoginUserLogin);
//            EditText etPass = ((Activity) ctx).findViewById(R.id.etLoginUserPassword);
//
//            etEmail.setText("");
//            etPass.setText("");
//
//            etEmail.setBackgroundResource(R.drawable.rounded_edittext_white);
//            etPass.setBackgroundResource(R.drawable.rounded_edittext_white);
//
//            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
//        }
    }

    // Εντολή #71207: texts of the WCF (VortexMicrosoftSignIn.MicrosoftSignInMessages, WcfLockout.InactiveUserMessage)
    private static final String MICROSOFT_UNREACHABLE = "Microsoft could not be reached. Please try again later.";
    private static final String MICROSOFT_INACTIVE = "User is inactive";

    private static int parseUserId(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /** Εντολή #71207: the WCF refused the Microsoft sign-in (Msg "1"): its message, translated when known. */
    private void microsoftRefused(String errorMessage) {
        String message = MyLocalization.localizedMicrosoftMessage(ctx, errorMessage);

        if (reSync) {
            Toast.makeText(MyApplication.getContext(), message, Toast.LENGTH_LONG).show();
            if (errorMessage.equals(MICROSOFT_UNREACHABLE)) {
                return; // the WCF could not reach Microsoft: not a reason to sign the user out
            }
            MyPrefs.setString(PREF_DATA_ASSIGNMENTS, "");
            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
            ((Activity) ctx).finishAffinity();

            Intent intent = new Intent(ctx, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            ctx.startActivity(intent);
        } else {
            MyDialogs.showOK(ctx, message);
            MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
        }
    }
}
