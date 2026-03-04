package com.example.uniread;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class NameInputActivity extends AppCompatActivity {

    private Button btnBackInput;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_name_input);

        btnBackInput = findViewById(R.id.btnBackInput);
        EditText etUserName = findViewById(R.id.etUserName);
        Button btnProceed = findViewById(R.id.btnProceed);


        //BUTTON BACK
        btnBackInput.setOnClickListener(v -> {
            Intent intent = new Intent(NameInputActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        //GET USERNAME
        btnProceed.setOnClickListener(v -> {
            String name = etUserName.getText().toString().trim();

            if (name.isEmpty()) {
                Toast.makeText(this, "Name is required to proceed, Sir.", Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(NameInputActivity.this, QuizActivity.class);
                intent.putExtra("USER_NAME", name);
                startActivity(intent);
                finish();
            }
        });
    }
}