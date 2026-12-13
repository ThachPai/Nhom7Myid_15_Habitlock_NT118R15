package com.example.habitlock.ui.main;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.habitlock.R;
import com.example.habitlock.utils.BottomNavHelper;

public class ShopActivity extends AppCompatActivity {

    private int karmaCoins = 450;
    private TextView tvCoins;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        BottomNavHelper.setupBottomNav(this);

        // If we want to find redeem buttons in activity_shop.xml, let's make sure they have IDs or click handlers
        // In activity_shop.xml, buttons are added statically. We can add click handling or programmatically hook them up if we give them IDs.
    }
}
