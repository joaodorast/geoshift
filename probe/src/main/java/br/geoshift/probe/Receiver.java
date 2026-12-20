package br.geoshift.probe;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;

public class Receiver extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView output = new TextView(this);
        output.setTextSize(22);
        output.setGravity(android.view.Gravity.CENTER);
        if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            output.setText("Recebido localmente\n" + getIntent().getStringExtra(Intent.EXTRA_TEXT));
        }
        setContentView(output);
    }
}
