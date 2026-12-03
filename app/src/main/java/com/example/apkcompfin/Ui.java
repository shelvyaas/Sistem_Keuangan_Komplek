package com.example.apkcompfin;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import java.util.Calendar;
import java.util.List;

/** Helper kecil untuk spinner, dialog, dan date picker. */
public final class Ui {
    private Ui() {}

    public static void setupSpinner(Spinner sp, List<String> items) {
        ArrayAdapter<String> ad = new ArrayAdapter<>(sp.getContext(), R.layout.spinner_item, items);
        ad.setDropDownViewResource(R.layout.spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setPopupBackgroundResource(R.drawable.bg_input_field);
    }

    public static void onBack(Activity a, int viewId) {
        View v = a.findViewById(viewId);
        if (v != null) v.setOnClickListener(x -> a.finish());
    }

    public interface Yes { void run(); }

    public static void confirm(Context c, String title, String msg, String yesLabel, Yes yes) {
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton(yesLabel, (d, w) -> yes.run())
                .setNegativeButton("Batal", null)
                .show();
    }

    public static void info(Context c, String title, String msg) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }

    /** EditText tanggal: klik -> date picker, hasil dd/MM/yyyy. */
    public static void bindDatePicker(final EditText et) {
        et.setFocusable(false);
        et.setClickable(true);
        et.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            long cur = Utils.parseDate(et.getText().toString());
            if (cur > 0) cal.setTimeInMillis(cur);
            new DatePickerDialog(et.getContext(), (view, y, m, d) ->
                    et.setText(String.format(java.util.Locale.US, "%02d/%02d/%04d", d, m + 1, y)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });
    }
}
