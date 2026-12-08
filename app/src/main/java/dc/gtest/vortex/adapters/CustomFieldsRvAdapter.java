package dc.gtest.vortex.adapters;

import dc.gtest.vortex.support.CustomFieldDates;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.SwitchCompat;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import dc.gtest.vortex.R;
import dc.gtest.vortex.activities.CustomFieldDetailsActivity;
import dc.gtest.vortex.models.CustomFieldModel;
import dc.gtest.vortex.support.MyCanEdit;
import dc.gtest.vortex.support.MyJsonParser;
import dc.gtest.vortex.support.MyPrefs;
import dc.gtest.vortex.support.MyUtils;
import static dc.gtest.vortex.support.MyGlobals.CUSTOM_FIELDS_LIST;
import static dc.gtest.vortex.support.MyGlobals.SELECTED_ASSIGNMENT;
import static dc.gtest.vortex.support.MyGlobals.SELECTED_CUSTOM_FIELD;
import static dc.gtest.vortex.support.MyPrefs.PREF_FILE_IS_CHECKED_IN;

public class CustomFieldsRvAdapter extends RecyclerView.Adapter<CustomFieldsRvAdapter.ViewHolder> {

//    private final String LOG_TAG = "myLogs: " + this.getClass().getSimpleName();

    private final List<CustomFieldModel> mValues;
      private final Context ctx;

    private final String selectMeasurement;
    private final String vortexTable;
    //private boolean IsNewZone = false;

    private ViewHolder mHolder;
    private int mYear = 0;
    private int mMonth = 0;
    private int mDay = 0;
    private int mHour = 0;
    private int mMinute = 0;
    private Calendar c;


    public CustomFieldsRvAdapter(List<CustomFieldModel> items, Context ctx, String selectMeasurement, String vortexTable) {
        mValues = items;
        this.ctx = ctx;
        this.selectMeasurement = selectMeasurement;
        this.vortexTable = vortexTable;

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_custom_field_edit, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final ViewHolder holder, final int position) {

        holder.mItem = mValues.get(position);

//        if(NEW_INSTALLATION_ZONE.getZoneId().equals("-1")) {
//            IsNewZone = true;
//        }


        String DataType = holder.mItem.getCustomFieldDataType();
        boolean IsDateTime = false;
        boolean IsBoolean = false;
        boolean IsString = false;
        boolean IsInt = false;
        boolean IsDouble = false;
        boolean IsMasterDetail = false;
        switch (DataType){
            case "System.Boolean":
                IsBoolean = true;
                break;
            case "System.DateTime":
                IsDateTime = true;
                break;
            case "System.Date":
                IsDateTime = true;
                break;
            case "System.String":
                IsString = true;
                break;
            case "System.Int32":
                IsInt = true;
                break;
            case "System.Double":
                IsDouble = true;
                break;
            case "MasterDetail":
                IsMasterDetail = true;
                break;
        }

        //holder.tvCustomFieldDescription.setText(mValues.get(position).getCustomFieldDescription());
        holder.tvCustomFieldDescription.setText(holder.mItem.getCustomFieldDescription() + ": ");

        if (holder.mItem.getHasValues()) {
            holder.swCustomFieldBool.setVisibility(View.GONE);
            holder.etCustomFieldValue.setVisibility(View.GONE);
        } else {
            holder.spCustomFieldDV.setVisibility(View.GONE);

            if(IsBoolean){
                holder.etCustomFieldValue.setVisibility(View.GONE);
                holder.spCustomFieldDV.setVisibility(View.GONE);
            }else{
                holder.swCustomFieldBool.setVisibility(View.GONE);
            }

            if(IsDateTime){
                holder.etCustomFieldValue.setFocusable(false);
                holder.etCustomFieldValue.setFocusableInTouchMode(false);
            } else {
                holder.etCustomFieldValue.setFocusable(true);
                holder.etCustomFieldValue.setFocusableInTouchMode(true);
            }

            if(IsString){
                holder.etCustomFieldValue.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                holder.etCustomFieldValue.setMovementMethod(LinkMovementMethod.getInstance());
            }else if(IsInt){
                holder.etCustomFieldValue.setInputType(InputType.TYPE_CLASS_NUMBER);
            } else if(IsDouble){
                holder.etCustomFieldValue.setInputType(InputType.TYPE_CLASS_TEXT);
            }
        }

        if(IsMasterDetail){
            holder.etCustomFieldValue.setMovementMethod(LinkMovementMethod.getInstance());
            holder.tvToCustomFieldDetails.setVisibility(View.VISIBLE);
            if(holder.mItem.getCustomFieldDetails().size() > 0){
                holder.tvToCustomFieldDetails.setBackgroundResource(R.drawable.ic_chevron_right_blue_24dp);
            }else{
                holder.tvToCustomFieldDetails.setBackgroundResource(R.drawable.ic_chevron_right_gray_24dp);
            }
        } else {
            holder.tvToCustomFieldDetails.setVisibility(View.GONE);
        }

        // setup switch
        holder.swCustomFieldBool.setOnCheckedChangeListener(null);
        holder.swCustomFieldBool.setChecked(holder.mItem.getCustomFieldValue().equalsIgnoreCase("true"));
        holder.swCustomFieldBool.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                holder.mItem.setCustomFieldValue("True");
            } else {
                holder.mItem.setCustomFieldValue("False");
            }

            String customFieldId = holder.mItem.getCustomFieldId();
            String value = holder.mItem.getCustomFieldValue();
            if(value.length() == 0){value = "false";}
            setValueInCustomFieldModel(customFieldId, value);

        });

        // setup filling value
        if(IsDateTime){
            holder.etCustomFieldValue.setOnClickListener(v -> {

                //globalMandatoryTaskPosition = holder.getAdapterPosition();
                String DateTimeString = holder.mItem.getCustomFieldValue();

                // order #71576: a value with or without a time, never a crash; not a date -> the pickers open on today / now
                int[] parsedDate = CustomFieldDates.parse(DateTimeString);
                if (parsedDate != null) {
                    mDay = parsedDate[0];
                    mMonth = parsedDate[1];
                    mYear = parsedDate[2];
                    mHour = parsedDate[3];
                    mMinute = parsedDate[4];
                } else {
                    mDay = 0;
                    mMonth = 0;
                    mYear = 0;
                    mHour = 0;
                    mMinute = 0;
                }

                mHolder = holder;
                show_DatePicker();

            });
        }

        if(IsMasterDetail){
            holder.tvToCustomFieldDetails.setOnClickListener(v -> {
                SELECTED_CUSTOM_FIELD = holder.mItem;
                Intent intent = new Intent(ctx, CustomFieldDetailsActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                ctx.startActivity(intent);
            });
        }

        holder.etCustomFieldValue.setText(holder.mItem.getCustomFieldValue());
        holder.etCustomFieldValue.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                holder.mItem.setCustomFieldValue(s.toString());

                String customFieldId = holder.mItem.getCustomFieldId();
                String value = holder.mItem.getCustomFieldValue();
                setValueInCustomFieldModel(customFieldId, value);

            }
            @Override
            public void afterTextChanged(Editable s) {
            }
        });


        // setup spinner
        if(holder.spCustomFieldDV.getVisibility() == View.VISIBLE){
            try {

                String InitialValue = "";
                String customFieldId = holder.mItem.getCustomFieldId();
                String cfdvValues = "";
                switch(vortexTable){
                    case "ProjectInstallations":
                        cfdvValues = MyPrefs.getStringWithFileName(MyPrefs.PREF_FILE_INSTALLATIONS_CF_DEFAULT_VALUES_DATA_FOR_SHOW, "0", "");
                        break;
                    case "Company":
                        cfdvValues = MyPrefs.getStringWithFileName(MyPrefs.PREF_FILE_COMPANY_CF_DEFAULT_VALUES_DATA_FOR_SHOW, "0", "");
                        break;
                    case "Det":
                        cfdvValues = MyPrefs.getStringWithFileName(MyPrefs.PREF_FILE_DET_CF_DEFAULT_VALUES_DATA_FOR_SHOW, "0", "");
                        break;
                }

                JSONArray jArrayDefaultValues = new JSONArray(cfdvValues);
                List<String> dValues = new ArrayList<>();
                for (int i = 0; i < jArrayDefaultValues.length(); i++) {
                    JSONObject oneObject = jArrayDefaultValues.getJSONObject(i);
                    if(MyJsonParser.getStringValue(oneObject, "BelongsToCustomFieldId", "").equals(customFieldId)){
                        dValues.add(MyJsonParser.getStringValue(oneObject, "DefaultValue", ""));
                        if (MyJsonParser.getBooleanValue(oneObject, "Initial", false)){
                            InitialValue = MyJsonParser.getStringValue(oneObject, "DefaultValue", "");
                        }
                    }
                }

                String[] newValuesArray = new String[dValues.size() + 1];

                newValuesArray[0] = selectMeasurement;

                for (int i = 0; i < dValues.size(); i++) {
                    newValuesArray[i+1] = dValues.get(i);
                }

                holder.spCustomFieldDV.setAdapter(new MySpinnerAdapter(ctx, newValuesArray));

                holder.spCustomFieldDV.setOnItemSelectedListener(null);

                for (int j = 1; j < newValuesArray.length; j++) {

                    if(holder.mItem.getCustomFieldValue().isEmpty()){ //////
//                        if (newValuesArray[j].equals(InitialValue) && IsNewZone) { /////
//                            holder.spCustomFieldDV.setSelection(j); //////
//                        }
                    } else {
                        if (newValuesArray[j].equals(holder.mItem.getCustomFieldValue())) {
                            holder.spCustomFieldDV.setSelection(j);
                        }
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }

            holder.spCustomFieldDV.setOnTouchListener((parent, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    MyUtils.hideKeypad(holder.etCustomFieldValue);
                    holder.spCustomFieldDV.setFocusable(true);
                    holder.spCustomFieldDV.setFocusableInTouchMode(true);
                    holder.spCustomFieldDV.requestFocus();
                    holder.spCustomFieldDV.performClick();
                }
                return true;
            });



            holder.spCustomFieldDV.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position != 0) {
                        holder.mItem.setCustomFieldValue(holder.spCustomFieldDV.getSelectedItem().toString());
                    } else {
                        holder.mItem.setCustomFieldValue("");
                    }

                    String customFieldId = holder.mItem.getCustomFieldId();
                    String value = holder.mItem.getCustomFieldValue();
                    setValueInCustomFieldModel(customFieldId, value);

                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        }


        // setup enabled / disabled
        boolean disableEditing = false;
        if(vortexTable.equals("Det")){
            boolean isCheckedIn = MyPrefs.getBooleanWithFileName(PREF_FILE_IS_CHECKED_IN, SELECTED_ASSIGNMENT.getAssignmentId(), false);
            disableEditing = !isCheckedIn;
        }

        if (holder.mItem.getEditable() && !disableEditing) {
            holder.llCustomFieldContent.setBackgroundColor(ContextCompat.getColor(ctx, R.color.light_blue_50));
            holder.swCustomFieldBool.setEnabled(true);
            //holder.etCustomFieldValue.setEnabled(true);
            holder.etCustomFieldValue.setInputType(InputType.TYPE_CLASS_TEXT);
            holder.spCustomFieldDV.setEnabled(true);
            holder.tvToCustomFieldDetails.setEnabled(true);
        } else {
            holder.llCustomFieldContent.setBackgroundColor(ContextCompat.getColor(ctx, R.color.grey_300));
            holder.swCustomFieldBool.setEnabled(false);
            //holder.etCustomFieldValue.setEnabled(false);
            holder.etCustomFieldValue.setInputType(InputType.TYPE_NULL);
            holder.spCustomFieldDV.setEnabled(false);
            holder.tvToCustomFieldDetails.setEnabled(false);
        }
    }

    @Override
    public int getItemCount() {
        return mValues.size();
    }


    private void show_DatePicker() {
        c = Calendar.getInstance();

        if(mYear == 0) {
            mYear = Calendar.getInstance().get(Calendar.YEAR);
            mMonth = Calendar.getInstance().get(Calendar.MONTH)+1;
            mDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH) ;
        }


        int mYearParam = mYear;
        int mMonthParam = mMonth-1;
        int mDayParam = mDay;

        DatePickerDialog datePickerDialog = new DatePickerDialog(ctx,
                new DatePickerDialog.OnDateSetListener() {

                    @Override
                    public void onDateSet(DatePicker view, int year,
                                          int monthOfYear, int dayOfMonth) {
                        mMonth = monthOfYear + 1;
                        mYear=year;
                        mDay=dayOfMonth;

                        show_TimePicker();

                    }
                }, mYearParam, mMonthParam, mDayParam);

        datePickerDialog.show();
    }


    private void show_TimePicker() {

        if (mHour == 0) {
            mHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) ;
            mMinute = Calendar.getInstance().get(Calendar.MINUTE);
        }


        TimePickerDialog timePickerDialog = new TimePickerDialog(ctx,
                new TimePickerDialog.OnTimeSetListener() {

                    @Override
                    public void onTimeSet(TimePicker view, int pHour,
                                          int pMinute) {

                        mHour = pHour;
                        mMinute = pMinute;

                        String sYear = Integer.toString(mYear);
                        String sMonth = Integer.toString(mMonth);
                        String sDay = Integer.toString(mDay);
                        String sHour = Integer.toString(mHour);
                        String sMinute = Integer.toString(mMinute);

                        if(sMonth.length() == 1){sMonth = "0" + sMonth;}
                        if(sDay.length() == 1){sDay = "0" + sDay;}
                        if(sHour.length() == 1){sHour = "0" + sHour;}
                        if(sMinute.length() == 1){sMinute = "0" + sMinute;}

                        String dateTimeValue = sDay + "/" + sMonth + "/" + sYear + " " + sHour + ":" + sMinute;

                        //mValues.get(globalMandatoryTaskPosition).setMeasurementValue(dateTimeValue);
                        mHolder.etCustomFieldValue.setText(dateTimeValue);

                        mYear = 0;
                        mMonth = 0;
                        mDay = 0;
                        mHour = 0;
                        mMinute = 0;

                    }
                }, mHour, mMinute, true);

        timePickerDialog.show();
    }


    private void setValueInCustomFieldModel(String customFieldId, String value){

        for (int i = 0; i < CUSTOM_FIELDS_LIST.size(); i++){
            if(CUSTOM_FIELDS_LIST.get(i).getCustomFieldId().equals(customFieldId)){
                CUSTOM_FIELDS_LIST.get(i).setCustomFieldValue(value);
            }
        }

    }


    public class ViewHolder extends RecyclerView.ViewHolder {
        final View mView;
        final TextView tvCustomFieldDescription;
        final SwitchCompat swCustomFieldBool;
        final EditText etCustomFieldValue;
        final Spinner spCustomFieldDV;
        final TextView tvToCustomFieldDetails;
        final LinearLayout llCustomFieldContent;
        final LinearLayout llCustomFieldEdit;
        CustomFieldModel mItem;

        public ViewHolder(View view) {
            super(view);
            mView = view;
            tvCustomFieldDescription = view.findViewById(R.id.tvCustomFieldDescription);
            swCustomFieldBool = view.findViewById(R.id.swCustomFieldBool);
            etCustomFieldValue = view.findViewById(R.id.etCustomFieldValue);
            spCustomFieldDV = view.findViewById(R.id.spCustomFieldDV);
            llCustomFieldContent = view.findViewById(R.id.llCustomFieldContent);
            llCustomFieldEdit = view.findViewById(R.id.llCustomFieldEdit);
            tvToCustomFieldDetails = view.findViewById(R.id.tvToCustomFieldDetails);

        }
    }
}
