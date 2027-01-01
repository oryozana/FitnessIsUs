package com.example.fitnessisus;

import android.graphics.Color;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class EdgeToEdgeHelper {

    public static void setup(AppCompatActivity activity) {
        setup(activity, false);
    }

    public static void setup(AppCompatActivity activity, boolean darkNavBar) {
        SystemBarStyle navStyle = darkNavBar
                ? SystemBarStyle.dark(Color.TRANSPARENT)
                : SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(activity, SystemBarStyle.dark(Color.TRANSPARENT), navStyle);
    }

    public static void applyStatusBarColor(AppCompatActivity activity) {
        View decorContent = activity.findViewById(androidx.appcompat.R.id.decor_content_parent);
        if (decorContent != null) {
            decorContent.setBackgroundColor(ContextCompat.getColor(activity, R.color.status_bar_bg));
        }
    }

    public static void applyAllInsets(AppCompatActivity activity, View view) {
        if (view == null)
            return;

        final int padLeft = view.getPaddingLeft();
        final int padTop = view.getPaddingTop();
        final int padRight = view.getPaddingRight();
        final int padBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );
            v.setPadding(
                    padLeft + bars.left,
                    padTop + bars.top,
                    padRight + bars.right,
                    padBottom + bars.bottom
            );
            return insets;
        });
    }

    public static void applyTopAndSideInsets(AppCompatActivity activity, View view) {
        if (view == null)
            return;

        final int padLeft = view.getPaddingLeft();
        final int padTop = view.getPaddingTop();
        final int padRight = view.getPaddingRight();
        final int padBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                    padLeft + bars.left,
                    padTop + bars.top,
                    padRight + bars.right,
                    padBottom
            );
            return insets;
        });
    }
}
