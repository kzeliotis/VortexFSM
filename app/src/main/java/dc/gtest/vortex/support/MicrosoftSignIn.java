package dc.gtest.vortex.support;

import android.app.Activity;
import android.content.Context;
import android.os.Looper;
import android.util.Log;

import com.microsoft.identity.client.AcquireTokenSilentParameters;
import com.microsoft.identity.client.AuthenticationCallback;
import com.microsoft.identity.client.IAccount;
import com.microsoft.identity.client.IAuthenticationResult;
import com.microsoft.identity.client.ISingleAccountPublicClientApplication;
import com.microsoft.identity.client.Prompt;
import com.microsoft.identity.client.PublicClientApplication;
import com.microsoft.identity.client.SignInParameters;
import com.microsoft.identity.client.exception.MsalClientException;
import com.microsoft.identity.client.exception.MsalException;
import com.microsoft.identity.client.exception.MsalServiceException;
import com.microsoft.identity.client.exception.MsalUiRequiredException;
import com.microsoft.identity.client.exception.MsalUserCancelException;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dc.gtest.vortex.R;

/**
 * Εντολή #71207 (Φάση 4): σύνδεση με λογαριασμό Microsoft (Entra ID) μέσω MSAL, εγγραφή «Vortex Suite», single account, broker.
 * <p>
 * Η εφαρμογή παίρνει μόνο το id_token και το στέλνει μία φορά στο GetUserAuthentication του WCF του πελάτη, που το επαληθεύει και
 * αποφασίζει τον χειριστή. Το token δεν γράφεται ποτέ σε log, prefs, Crashlytics ή μήνυμα, και δεν αποθηκεύεται εδώ: το refresh token
 * το κρατά το cache του MSAL ή ο broker. Τα σφάλματα γράφονται μόνο με την κλάση και τον κωδικό τους.
 */
public final class MicrosoftSignIn {

    /** The value of PREF_LOGIN_METHOD after a Microsoft sign-in. */
    public static final String LOGIN_METHOD = "microsoft";

    /** Απόφαση Κίμωνα 17/11: μόνο τα scopes του OpenID Connect· το WCF χρειάζεται μόνο το id_token. */
    private static final List<String> SCOPES = Arrays.asList("openid", "profile");

    private static final String TAG = "myLogs: MicrosoftSignIn";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private static ISingleAccountPublicClientApplication app;

    private MicrosoftSignIn() {
    }

    public interface SignInCallback {
        /** UI thread. The id_token of this sign-in: use it once, do not keep it. */
        void onIdToken(String idToken);

        /** UI thread. The user closed the Microsoft window. */
        void onCancel();

        /** UI thread. {@code reason} is for the log only (class and error code, never a token). */
        void onError(String reason);
    }

    public enum SilentStatus {
        /** A fresh id_token. */
        OK,
        /** No account, or Microsoft wants the user again (password changed, MFA, revoked, account disabled). */
        UI_REQUIRED,
        /** Network or Microsoft not available: keep the user signed in, offline. */
        UNAVAILABLE
    }

    public static final class SilentResult {
        public final SilentStatus status;
        public final String idToken;

        SilentResult(SilentStatus status, String idToken) {
            this.status = status;
            this.idToken = idToken;
        }

        @Override
        public String toString() {
            return "SilentResult(" + status + ")"; // never the token
        }
    }

    private static synchronized ISingleAccountPublicClientApplication app(Context ctx) throws MsalException, InterruptedException {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("MSAL must not be created on the main thread");
        }
        if (app == null) {
            app = PublicClientApplication.createSingleAccountPublicClientApplication(ctx.getApplicationContext(), R.raw.msal_auth_config);
        }
        return app;
    }

    /**
     * The first sign-in from the login screen: the Microsoft window (broker if installed, else a Custom Tab), the customer's MFA and
     * Conditional Access there. An account left from an earlier sign-in is signed out first, so the user always picks the account.
     */
    public static void signInInteractive(Activity activity, String loginHint, SignInCallback cb) {
        final Context appCtx = activity.getApplicationContext();
        final String hint = loginHint != null && loginHint.trim().contains("@") ? loginHint.trim() : null;

        EXECUTOR.execute(() -> {
            final ISingleAccountPublicClientApplication a;
            try {
                a = app(appCtx);
                if (a.getCurrentAccount().getCurrentAccount() != null) {
                    a.signOut();
                }
            } catch (Exception e) {
                String reason = reason(e);
                Log.w(TAG, "sign-in not started: " + reason);
                activity.runOnUiThread(() -> cb.onError(reason));
                return;
            }

            SignInParameters parameters = SignInParameters.builder()
                    .withActivity(activity)
                    .withLoginHint(hint)
                    .withScopes(SCOPES)
                    .withPrompt(Prompt.SELECT_ACCOUNT)
                    .withCallback(new AuthenticationCallback() {
                        @Override
                        public void onSuccess(IAuthenticationResult result) {
                            String idToken = result.getAccount() != null ? result.getAccount().getIdToken() : null;
                            activity.runOnUiThread(() -> {
                                if (idToken == null || idToken.isEmpty()) {
                                    Log.w(TAG, "sign-in returned no id_token");
                                    cb.onError("no id_token");
                                } else {
                                    cb.onIdToken(idToken);
                                }
                            });
                        }

                        @Override
                        public void onError(MsalException e) {
                            if (e instanceof MsalUserCancelException) {
                                activity.runOnUiThread(cb::onCancel);
                                return;
                            }
                            String reason = reason(e);
                            Log.w(TAG, "sign-in failed: " + reason);
                            activity.runOnUiThread(() -> cb.onError(reason));
                        }

                        @Override
                        public void onCancel() {
                            activity.runOnUiThread(cb::onCancel);
                        }
                    })
                    .build();

            activity.runOnUiThread(() -> a.signIn(parameters));
        });
    }

    /**
     * Re-login (start-up, sync): a NEW id_token for the signed-in account, without UI. Background thread only (it blocks).
     * forceRefresh: never a cached token, because the WCF accepts a token only while fresh and only once.
     */
    public static SilentResult acquireFreshIdTokenBlocking(Context ctx) {
        try {
            ISingleAccountPublicClientApplication a = app(ctx);
            IAccount account = a.getCurrentAccount().getCurrentAccount();
            if (account == null) {
                return new SilentResult(SilentStatus.UI_REQUIRED, null);
            }

            AcquireTokenSilentParameters parameters = new AcquireTokenSilentParameters.Builder()
                    .forAccount(account)
                    .fromAuthority(account.getAuthority())
                    .withScopes(SCOPES)
                    .forceRefresh(true)
                    .build();

            IAuthenticationResult result = a.acquireTokenSilent(parameters);
            String idToken = result.getAccount() != null ? result.getAccount().getIdToken() : null;
            if (idToken == null || idToken.isEmpty()) {
                Log.w(TAG, "silent sign-in returned no id_token");
                return new SilentResult(SilentStatus.UNAVAILABLE, null);
            }
            return new SilentResult(SilentStatus.OK, idToken);

        } catch (MsalUiRequiredException e) {
            Log.w(TAG, "silent sign-in needs the user: " + reason(e));
            return new SilentResult(SilentStatus.UI_REQUIRED, null);
        } catch (MsalServiceException e) {
            // audit NIT 3: a permanent refusal of the account / the app = the user must sign in again; network, timeout, 5xx = offline
            Log.w(TAG, "silent sign-in failed: " + reason(e));
            return new SilentResult(isPermanentServiceError(e.getErrorCode()) ? SilentStatus.UI_REQUIRED : SilentStatus.UNAVAILABLE, null);
        } catch (MsalClientException e) {
            Log.w(TAG, "silent sign-in failed: " + reason(e));
            return new SilentResult(MsalClientException.NO_CURRENT_ACCOUNT.equals(e.getErrorCode())
                    ? SilentStatus.UI_REQUIRED : SilentStatus.UNAVAILABLE, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new SilentResult(SilentStatus.UNAVAILABLE, null);
        } catch (Exception e) {
            // MsalServiceException (Microsoft not available) and anything unexpected: not a reason to sign the user out
            Log.w(TAG, "silent sign-in failed: " + reason(e));
            return new SilentResult(SilentStatus.UNAVAILABLE, null);
        }
    }

    /** Logout, or a sign-in with password / Google: forget the Microsoft account of this app (in the broker: only for this app). */
    public static void signOutInBackground(Context ctx) {
        final Context appCtx = ctx.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                ISingleAccountPublicClientApplication a = app(appCtx);
                if (a.getCurrentAccount().getCurrentAccount() != null) {
                    a.signOut();
                }
            } catch (Exception e) {
                Log.w(TAG, "sign-out failed: " + reason(e));
            }
        });
    }

    /** Error codes of the token endpoint that a retry will not change (audit NIT 3). */
    static boolean isPermanentServiceError(String errorCode) {
        return MsalUiRequiredException.INVALID_GRANT.equals(errorCode)
                || "interaction_required".equals(errorCode)          // no MSAL public constant
                || MsalServiceException.UNAUTHORIZED_CLIENT.equals(errorCode)
                || "invalid_client".equals(errorCode);               // no MSAL public constant
    }

    private static String reason(Exception e) {
        if (e instanceof MsalException) {
            return e.getClass().getSimpleName() + " " + ((MsalException) e).getErrorCode();
        }
        return e.getClass().getSimpleName();
    }
}
