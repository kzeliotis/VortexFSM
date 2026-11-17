package dc.gtest.vortex.support;

import static androidx.core.content.ContextCompat.startActivity;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.preference.PreferenceManager;
//import com.google.android.material.navigation.NavigationView;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
//import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;

import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.navigation.NavigationView;
import com.google.zxing.integration.android.IntentIntegrator;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import dc.gtest.vortex.BuildConfig;
import dc.gtest.vortex.R;
import dc.gtest.vortex.activities.ApiUrlSettingsActivity;
import dc.gtest.vortex.activities.AssignmentsActivity;
import dc.gtest.vortex.activities.BaseDrawerActivity;
import dc.gtest.vortex.activities.CustomFieldsActivity;
import dc.gtest.vortex.activities.LoginActivity;
import dc.gtest.vortex.activities.MapsActivity;
import dc.gtest.vortex.activities.NewAssignmentActivity;
import dc.gtest.vortex.activities.NewCustomerActivity;
import dc.gtest.vortex.activities.PhotoSettingsActivity;
import dc.gtest.vortex.activities.ProductsActivity;
import dc.gtest.vortex.activities.SearchCustomersActivity;
import dc.gtest.vortex.activities.ManualsActivity;
import dc.gtest.vortex.api.SendDiagnostics;
import dc.gtest.vortex.application.MyApplication;

import static dc.gtest.vortex.support.MyGlobals.CONST_EN;
import static dc.gtest.vortex.support.MyGlobals.CONST_GR;
import static dc.gtest.vortex.support.MyGlobals.KEY_DOWNLOAD_ALL_DATA;
import static dc.gtest.vortex.support.MyGlobals.KEY_ID_SCANNED_SERIAL;
import static dc.gtest.vortex.support.MyGlobals.KEY_ID_SEARCH;
import static dc.gtest.vortex.support.MyGlobals.KEY_VORTEX_TABLE;
import static dc.gtest.vortex.support.MyLocalization.localized_cancel;
import static dc.gtest.vortex.support.MyLocalization.localized_clear_cache_warning;
import static dc.gtest.vortex.support.MyLocalization.localized_company_custom_fields;
import static dc.gtest.vortex.support.MyLocalization.localized_company_website;
import static dc.gtest.vortex.support.MyLocalization.localized_diagnostics_failed;
import static dc.gtest.vortex.support.MyLocalization.localized_diagnostics_ready;
import static dc.gtest.vortex.support.MyLocalization.localized_host_server_settings;
import static dc.gtest.vortex.support.MyLocalization.localized_log_out;
import static dc.gtest.vortex.support.MyLocalization.localized_manuals;
import static dc.gtest.vortex.support.MyLocalization.localized_new_assignment;
import static dc.gtest.vortex.support.MyLocalization.localized_new_customer;
import static dc.gtest.vortex.support.MyLocalization.localized_photo_settings;
import static dc.gtest.vortex.support.MyLocalization.localized_preparing_diagnostics;
import static dc.gtest.vortex.support.MyLocalization.localized_proceed;
import static dc.gtest.vortex.support.MyLocalization.localized_search_code;
import static dc.gtest.vortex.support.MyLocalization.localized_search_customers;
import static dc.gtest.vortex.support.MyLocalization.localized_send_diagnostics;
import static dc.gtest.vortex.support.MyLocalization.localized_send_diagnostics_accept;
import static dc.gtest.vortex.support.MyLocalization.localized_send_email;
import static dc.gtest.vortex.support.MyLocalization.localized_shared_prefs_exported;
import static dc.gtest.vortex.support.MyLocalization.localized_show_assignments;
import static dc.gtest.vortex.support.MyLocalization.localized_show_map;
import static dc.gtest.vortex.support.MyLocalization.localized_synchronize;
import static dc.gtest.vortex.support.MyPrefs.PREF_DEVICE_ID;
import static dc.gtest.vortex.support.MyPrefs.PREF_KEY_IS_LOGGED_IN;
import static dc.gtest.vortex.support.MyPrefs.PREF_LOGIN_METHOD;
import static dc.gtest.vortex.support.MyPrefs.PREF_KEY_SELECTED_LANGUAGE;
import static dc.gtest.vortex.support.MyPrefs.PREF_USER_NAME;

public class MySliderMenu {

    //private final String LOG_TAG = "myLogs: " + this.getClass().getSimpleName();

    private final Context ctx;
    private final Activity activity;
    private final Toolbar toolbar;
    private final DrawerLayout drawer;

    private final String userName;

    public MySliderMenu(Context ctx) {
        this.ctx = ctx;
        activity = (Activity) ctx;
        this.toolbar = activity.findViewById(R.id.toolbar);
        drawer = activity.findViewById(R.id.drawer_layout);
        userName = MyPrefs.getString(PREF_USER_NAME, "");
    }

    public void mySliderMenu() {

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(activity, drawer, toolbar, R.string.open_drawer, R.string.close_drawer);

        if (drawer != null) {
            drawer.addDrawerListener(toggle);

            // Add this listener to fix word wrap on first open. It scroll down and them up to initialize all items
            drawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
                @Override
                public void onDrawerOpened(View drawerView) {
                    NavigationView navigationView = activity.findViewById(R.id.nav_view);
                    if (navigationView == null) return;

                    // Find the internal RecyclerView and scroll to bottom to force all items to render
                    RecyclerView recyclerView = (RecyclerView) navigationView.getChildAt(0);
                    if (recyclerView == null) return;

                    recyclerView.scrollToPosition(recyclerView.getAdapter().getItemCount() - 1);

                    // Now wait for layout to complete after scroll
                    recyclerView.post(() -> {
                        applyLogoutTitleWordWrap(navigationView);
                        // Scroll back to top
                        recyclerView.scrollToPosition(0);
                    });

                    drawer.removeDrawerListener(this);
                }
            });

        }

        try {
            toggle.syncState();
        } catch (Exception e) {
            e.printStackTrace();
        }

        NavigationView navigationView = activity.findViewById(R.id.nav_view);

        if (navigationView != null) {

            View header = navigationView.getHeaderView(0);
            TextView tvVersion = header.findViewById(R.id.tvVersion);
            TextView tvDeviceId = header.findViewById(R.id.tvDeviceId);
            RadioButton rbEnglish = header.findViewById(R.id.rbEnglish);
            RadioButton rbGreek = header.findViewById(R.id.rbGreek);

            navigationView.getMenu().findItem(R.id.nav_manuals).setTitle(localized_manuals);
            navigationView.getMenu().findItem(R.id.nav_map).setTitle(localized_show_map);
            navigationView.getMenu().findItem(R.id.nav_new_assignment).setTitle(localized_new_assignment);
            navigationView.getMenu().findItem(R.id.nav_show_assignments).setTitle(localized_show_assignments);
            navigationView.getMenu().findItem(R.id.nav_new_customer).setTitle(localized_new_customer);
            navigationView.getMenu().findItem(R.id.nav_search_customers).setTitle(localized_search_customers);
            navigationView.getMenu().findItem(R.id.nav_synchronize).setTitle(localized_synchronize);
            navigationView.getMenu().findItem(R.id.nav_send_email).setTitle(localized_send_email);
            navigationView.getMenu().findItem(R.id.nav_photo_settings).setTitle(localized_photo_settings);
            navigationView.getMenu().findItem(R.id.nav_api_url_settings).setTitle(localized_host_server_settings);
            navigationView.getMenu().findItem(R.id.nav_website).setTitle(localized_company_website);
            navigationView.getMenu().findItem(R.id.nav_logout).setTitle(localized_log_out + " - " + userName);
            navigationView.getMenu().findItem(R.id.nav_company_custom_fields).setTitle(localized_company_custom_fields);
            navigationView.getMenu().findItem(R.id.nav_privacy_policy).setTitle("Privacy Policy");
            navigationView.getMenu().findItem(R.id.nav_search_code).setTitle(localized_search_code);
            navigationView.getMenu().findItem(R.id.nav_sendDiagnostics).setTitle(localized_send_diagnostics);

            tvVersion.setText(BuildConfig.VERSION_NAME);

            String deviceIdText = "Device ID: " + MyPrefs.getDeviceId(PREF_DEVICE_ID, "");
            tvDeviceId.setText(deviceIdText);

            if (MyPrefs.getString(PREF_KEY_SELECTED_LANGUAGE, CONST_EN).equals(CONST_GR)) {
                rbEnglish.setChecked(false);
                rbGreek.setChecked(true);
            } else {
                rbEnglish.setChecked(true);
                rbGreek.setChecked(false);
            }

            navigationView.setNavigationItemSelectedListener(item -> {

                Intent intent = null;

                switch (item.getItemId()) {

                    case R.id.nav_clearCache:
                        new AlertDialog.Builder(activity)
                                .setMessage(localized_clear_cache_warning)
                                .setPositiveButton(R.string.yes, (dialog, which) -> {
                                    dialog.dismiss();

                                    deleteCache(ctx);
                                    clearApplicationData(ctx);
                                    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx); //ctx.getSharedPreferences("com.vortex.app", Context.MODE_PRIVATE);
                                    prefs.edit().clear().commit();

                                })
                                .setNegativeButton(R.string.no, null)
                                .show();

                        break;

                    case R.id.nav_exportSharedPref:
                        File sourceLocation = new File("/data/data/dc.gtest.vortex/shared_prefs");
                        //String RootPath = Environment.getExternalStorageDirectory().toString();
                        File targetLocation = new File(ctx.getExternalFilesDir(null) + File.separator + "Shared_Pref_BackUp");
                        MyUtils.checkMakeDir(targetLocation);

                        try {
                            copyDirectory(sourceLocation, targetLocation);
                        } catch (IOException e) {
                            e.printStackTrace();
                        } finally {
                            Toast.makeText(MyApplication.getContext(), localized_shared_prefs_exported, Toast.LENGTH_LONG).show();
                        }
                        break;

                    case R.id.nav_manuals:
                        intent = new Intent(ctx, ManualsActivity.class);
                        break;

                    case R.id.nav_map:
                        intent = new Intent(ctx, MapsActivity.class);
                        break;

                    case R.id.nav_scan_code:

                        IntentIntegrator integrator = new IntentIntegrator(activity);
                        integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
                        integrator.setPrompt("Scan");
                        integrator.setCameraId(0);
                        integrator.setBeepEnabled(false);
                        integrator.setBarcodeImageEnabled(false);
                        integrator.setOrientationLocked(true);
                        integrator.setRequestCode(49375);
                        integrator.initiateScan();

                        break;

                    case R.id.nav_search_code:

                        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
                        builder.setTitle(localized_search_code);

                        final EditText input = new EditText(ctx);
                        input.setHint("Serial number");
                        input.setInputType(InputType.TYPE_CLASS_TEXT);
                        builder.setView(input);

                        builder.setPositiveButton("OK", (dialog, which) -> {
                            String serial = input.getText().toString().trim();

                            if (!serial.isEmpty()) {
                                Intent _intent = new Intent(ctx, ProductsActivity.class);
                                _intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                _intent.putExtra(KEY_ID_SEARCH, true);
                                _intent.putExtra(KEY_ID_SCANNED_SERIAL, serial);
                                ctx.startActivity(_intent);
//                            } else {
//                                Toast.makeText(ctx, "Please enter a serial number", Toast.LENGTH_SHORT).show();
                            }
                        });

                        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

                        builder.show();
                        break;

                    case R.id.nav_new_assignment:
                        intent = new Intent(ctx, NewAssignmentActivity.class);
                        break;

                    case R.id.nav_show_assignments:
                        if (!ctx.getClass().getSimpleName().equalsIgnoreCase("AssignmentsActivity")) {
                            intent = new Intent(ctx, AssignmentsActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            intent.putExtra(KEY_DOWNLOAD_ALL_DATA, false);
                            ctx.startActivity(intent);
                        }
                        break;

                    case R.id.nav_new_customer:
                        intent = new Intent(ctx, NewCustomerActivity.class);
                        break;

                    case R.id.nav_search_customers:
                        intent = new Intent(ctx, SearchCustomersActivity.class);
                        break;

                    case R.id.nav_synchronize:
                        new MySynchronize(ctx).mySynchronize(true);
                        break;

                    case R.id.nav_send_email:
                        intent = new Intent(Intent.ACTION_SENDTO);
                        intent.setData(Uri.parse("mailto:")); // only email apps should handle this

                        if (intent.resolveActivity(ctx.getPackageManager()) == null) {
                            intent = null;
                        }
                        break;

                    case R.id.nav_photo_settings:
                        intent = new Intent(ctx, PhotoSettingsActivity.class);
                        break;

                    case R.id.nav_api_url_settings:
                        intent = new Intent(ctx, ApiUrlSettingsActivity.class);
                        break;

                    case R.id.nav_website:
                        Uri website = Uri.parse(item.toString());
                        intent = new Intent(Intent.ACTION_VIEW, website);
                        break;

                    case R.id.nav_privacy_policy:
                        Uri privacyPolicyURL = Uri.parse("https://www.vortexsuite.com/en/privacy-policy");
                        intent = new Intent(Intent.ACTION_VIEW, privacyPolicyURL);
                        break;

                    case R.id.nav_logout:
                        MyPrefs.setBoolean(PREF_KEY_IS_LOGGED_IN, false);
                        // Εντολή #71207: a Microsoft user is signed out of Microsoft too (for this app only); the next sign-in asks again
                        if (MicrosoftSignIn.LOGIN_METHOD.equals(MyPrefs.getString(PREF_LOGIN_METHOD, ""))) {
                            MicrosoftSignIn.signOutInBackground(ctx);
                        }
                        MyPrefs.setString(PREF_LOGIN_METHOD, "");
                        activity.finishAffinity();

                        intent = new Intent(ctx, LoginActivity.class);
                        break;

                    case R.id.nav_company_custom_fields:
                        intent = new Intent(ctx, CustomFieldsActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        intent.putExtra(KEY_VORTEX_TABLE, "Company");

                        break;

                    case R.id.nav_sendDiagnostics:
                        new AlertDialog.Builder(ctx)
                                .setTitle(localized_send_diagnostics)
                                .setMessage(localized_send_diagnostics_accept)
                                .setPositiveButton(localized_proceed, (dialog, which) -> {
                                    // Show a progress indicator while working in background
                                    ProgressDialog progress = new ProgressDialog(ctx);
                                    progress.setMessage(localized_preparing_diagnostics);
                                    progress.setCancelable(false);
                                    progress.show();

                                    new Thread(() -> {
                                        // Step 1: Export shared prefs (reuse your existing logic)
                                        File sharedPrefsSource = new File("/data/data/dc.gtest.vortex/shared_prefs");
                                        File sharedPrefsBackup = new File(ctx.getExternalFilesDir(null) + File.separator + "Shared_Pref_BackUp");
                                        MyUtils.checkMakeDir(sharedPrefsBackup);
                                        try {
                                            copyDirectory(sharedPrefsSource, sharedPrefsBackup);
                                        } catch (IOException e) {
                                            e.printStackTrace();
                                        }

                                        // Step 2: Create the zip
                                        String diagnosticsInfo = DiagnosticsInfo.collect(ctx);
                                        File zipFile = MyLogs.createDiagnosticsZip(ctx);

                                        // Dismiss progress and notify user
                                        ((Activity) ctx).runOnUiThread(() -> {
                                            progress.dismiss();
                                            if (zipFile != null) {
                                                Toast.makeText(MyApplication.getContext(),
                                                        localized_diagnostics_ready,
                                                        Toast.LENGTH_SHORT).show();
                                                // Step 3: Upload — coming next
                                                new SendDiagnostics(ctx,diagnosticsInfo).execute(zipFile);
                                            } else {
                                                Toast.makeText(MyApplication.getContext(),
                                                        localized_diagnostics_failed,
                                                        Toast.LENGTH_LONG).show();
                                            }
                                        });
                                    }).start();
                                })
                                .setNegativeButton(localized_cancel, (dialog, which) -> dialog.dismiss())
                                .setIcon(android.R.drawable.ic_dialog_info)
                                .show();
                        break;
                }

                if (intent != null) {
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    ctx.startActivity(intent);
                }

                closeDrawer();

                return true;
            });
        }
    }

    private void applyLogoutTitleWordWrap(NavigationView navigationView) {
        ViewGroup menuView = (ViewGroup) navigationView.getChildAt(0);
        if (menuView == null) return;
        for (int i = 0; i < menuView.getChildCount(); i++) {
            View child = menuView.getChildAt(i);
            if (!(child instanceof ViewGroup)) continue;
            ViewGroup itemView = (ViewGroup) child;
            for (int j = 0; j < itemView.getChildCount(); j++) {
                View subChild = itemView.getChildAt(j);
                if (subChild instanceof TextView tv) {
                    String title = tv.getText().toString();
                    if (title.startsWith(localized_log_out) && title.contains("@")) {
                        tv.setMaxLines(3);
                        tv.setEllipsize(null);
                        return;
                    }
                }
            }
        }
    }

    public void mySwitchSliderMenuLanguage(View view) {

        NavigationView navigationView = activity.findViewById(R.id.nav_view);

        navigationView.getMenu().findItem(R.id.nav_manuals).setTitle(localized_manuals);
        navigationView.getMenu().findItem(R.id.nav_map).setTitle(localized_show_map);
        navigationView.getMenu().findItem(R.id.nav_new_assignment).setTitle(localized_new_assignment);
        navigationView.getMenu().findItem(R.id.nav_show_assignments).setTitle(localized_show_assignments);
        navigationView.getMenu().findItem(R.id.nav_new_customer).setTitle(localized_new_customer);
        navigationView.getMenu().findItem(R.id.nav_search_customers).setTitle(localized_search_customers);
        navigationView.getMenu().findItem(R.id.nav_synchronize).setTitle(localized_synchronize);
        navigationView.getMenu().findItem(R.id.nav_send_email).setTitle(localized_send_email);
        navigationView.getMenu().findItem(R.id.nav_photo_settings).setTitle(localized_photo_settings);
        navigationView.getMenu().findItem(R.id.nav_api_url_settings).setTitle(localized_host_server_settings);
        navigationView.getMenu().findItem(R.id.nav_website).setTitle(localized_company_website);
        navigationView.getMenu().findItem(R.id.nav_logout).setTitle(localized_log_out + " - " + userName);
        navigationView.getMenu().findItem(R.id.nav_company_custom_fields).setTitle(localized_company_custom_fields);
        navigationView.getMenu().findItem(R.id.nav_privacy_policy).setTitle("Privacy Policy");
        navigationView.getMenu().findItem(R.id.nav_search_code).setTitle(localized_search_code);
        navigationView.getMenu().findItem(R.id.nav_sendDiagnostics).setTitle(localized_send_diagnostics);



        closeDrawer();
    }

    public static void deleteCache(Context context) {
        try {
            File dir = context.getCacheDir();
            deleteDir(dir);
        } catch (Exception e) { e.printStackTrace();}


    }


    public static void copyDirectory(File sourceLocation , File targetLocation)
            throws IOException {


        if (sourceLocation.isDirectory()) {
            if (!targetLocation.exists() && !targetLocation.mkdirs()) {
                throw new IOException("Cannot create dir " + targetLocation.getAbsolutePath());
            }

            String[] children = sourceLocation.list();
            for (int i = 0; i < children.length; i++) {
                copyDirectory(new File(sourceLocation, children[i]),
                        new File(targetLocation, children[i]));
            }
        } else {

            // make sure the directory we plan to store the recording in exists
            File directory = targetLocation.getParentFile();
            if (directory != null && !directory.exists() && !directory.mkdirs()) {
                throw new IOException("Cannot create dir " + directory.getAbsolutePath());
            }

            InputStream in = new FileInputStream(sourceLocation);
            OutputStream out = new FileOutputStream(targetLocation);

            // Copy the bits from instream to outstream
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            in.close();
            out.close();
        }

    }


    public static boolean deleteDir(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            for (int i = 0; i < children.length; i++) {
                boolean success = deleteDir(new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
            return dir.delete();
        } else if(dir!= null && dir.isFile()) {
            return dir.delete();
        } else {
            return false;
        }
    }


    public void clearApplicationData(Context context) {
        File cacheDirectory = context.getCacheDir();
        File applicationDirectory = new File(cacheDirectory.getParent());
        if (applicationDirectory.exists()) {
            String[] fileNames = applicationDirectory.list();
            for (String fileName : fileNames) {
                if (!fileName.equals("lib")) {
                    deleteFile(new File(applicationDirectory, fileName));
                }
            }
        }
    }


    public static boolean deleteFile(File file) {
        boolean deletedAll = true;
        if (file != null) {
            if (file.isDirectory()) {
                String[] children = file.list();
                for (int i = 0; i < children.length; i++) {
                    deletedAll = deleteFile(new File(file, children[i])) && deletedAll;
                }
            } else {
                deletedAll = file.delete();
            }
        }

        return deletedAll;
    }

    private void closeDrawer() {
        if (drawer != null && drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        }
    }
}
