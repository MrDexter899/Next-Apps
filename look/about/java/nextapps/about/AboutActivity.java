package nextapps.about;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The family's About page: what the app is made from, its licence and its source. */
public class AboutActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        box.setFitsSystemWindows(true);
        box.addView(line(text("next_about_name"), 24));
        box.addView(line(text("next_about_body"), 16));
        String original = text("next_about_original_url");
        if (!original.isEmpty()) box.addView(link(text("next_about_open_original"), original));
        box.addView(link(text("next_about_open_source"), text("next_about_source_url")));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);
    }

    private String text(String name) {
        int id = getResources().getIdentifier(name, "string", getPackageName());
        return id == 0 ? "" : getString(id);
    }

    private TextView line(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextIsSelectable(true);
        view.setPadding(0, 0, 0, Math.round(16 * getResources().getDisplayMetrics().density));
        return view;
    }

    private Button link(String label, final String url) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (android.content.ActivityNotFoundException e) {
                button.setText(url);
            }
        });
        return button;
    }
}
