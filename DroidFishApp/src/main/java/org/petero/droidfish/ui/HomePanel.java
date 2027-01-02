package org.petero.droidfish.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import com.google.android.material.button.MaterialButton;
import org.petero.droidfish.R;

/** Shared, scrollable action lists, populated from the current controller and preferences. */
public final class HomePanel {
    private final LinearLayout content;
    private final Context context;

    public HomePanel(LinearLayout content, CharSequence title) {
        this.content = content;
        context = content.getContext();
        content.removeAllViews();
        heading(title, 28, R.color.md_theme_onSurface);
    }

    private int dp(int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    private void heading(CharSequence title, int size, int color) {
        TextView text = new TextView(context);
        text.setText(title);
        text.setTextColor(ContextCompat.getColor(context, color));
        text.setTextSize(size);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setPaddingRelative(dp(4), dp(size > 20 ? 4 : 18), 0, dp(8));
        androidx.core.view.ViewCompat.setAccessibilityHeading(text, true);
        content.addView(text);
    }

    public void note(int title) { heading(context.getString(title), 14, R.color.md_theme_onSurfaceVariant); }

    public void section(int title) { heading(context.getString(title), 15, R.color.md_theme_primary); }

    public void row(int icon, int label, Runnable action) {
        row(icon, context.getString(label), action, false);
    }

    public void row(int icon, String label, Runnable action, boolean featured) {
        MaterialButton button = new MaterialButton(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setMinimumHeight(dp(featured ? 72 : 60));
        button.setMinHeight(dp(featured ? 72 : 60));
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setCornerRadius(dp(16));
        button.setIconResource(icon);
        button.setIconSize(dp(24));
        button.setIconPadding(dp(16));
        button.setIconTintResource(featured ? R.color.md_theme_onPrimary : R.color.md_theme_primary);
        button.setBackgroundTintList(ContextCompat.getColorStateList(context,
                featured ? R.color.md_theme_primary : R.color.md_theme_surfaceContainerHigh));
        button.setTextColor(ContextCompat.getColor(context,
                featured ? R.color.md_theme_onPrimary : R.color.md_theme_onSurface));
        button.setOnClickListener(v -> action.run());
        content.addView(button, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
