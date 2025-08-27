package com.example.mapa;

import android.graphics.drawable.Animatable;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class LoaderActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loader);

        ImageView moto = findViewById(R.id.moto);
        if (moto.getDrawable() instanceof Animatable) {
            ((Animatable) moto.getDrawable()).start();
        }
    }
}
