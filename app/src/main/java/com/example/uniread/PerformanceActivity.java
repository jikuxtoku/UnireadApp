package com.example.uniread;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;

public class PerformanceActivity extends AppCompatActivity {

    private Button btnback;
    private LineChart chart;
    private TextView tvSummary;
    private Button btnReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_performance);



        btnback = findViewById(R.id.btnBackz);
        chart = findViewById(R.id.lineChart);
        tvSummary = findViewById(R.id.tvSummary);
        btnReset = findViewById(R.id.btnReset);

        Button btnLeaderboard = findViewById(R.id.btnLeaderboard);
        btnLeaderboard.setOnClickListener(v -> showLeaderboard());

        loadPerformanceData();

        btnReset.setOnClickListener(v -> resetPerformanceData());

        btnback.setOnClickListener(v -> {
            Intent intent = new Intent(PerformanceActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void loadPerformanceData() {
        SharedPreferences prefs = getSharedPreferences("quiz_performance", MODE_PRIVATE);
        int quizCount = prefs.getInt("quiz_count", 0);

        if (quizCount == 0) {
            tvSummary.setText("No quiz data yet. Take some quizzes to see your progress!");
            chart.setNoDataText("No performance data available.");
            return;

        }

        List<Entry> entries = new ArrayList<>();
        List<String> dates = new ArrayList<>();
        float total = 0;

        for (int i = 1; i <= quizCount; i++) {
            float score = prefs.getFloat("score_" + i, 0f);
            String date = prefs.getString("date_" + i, "N/A");

            entries.add(new Entry(i, score));
            dates.add(date);
            total += score;
        }

        float avg = total / quizCount;
        tvSummary.setText(String.format("You’ve taken %d quizzes.\nAverage Score: %.1f%%", quizCount, avg));

        LineDataSet dataSet = new LineDataSet(entries, "Quiz Performance (%)");
        dataSet.setColor(Color.parseColor("#3F51B5"));
        dataSet.setLineWidth(3f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setCircleColor(Color.parseColor("#D34DD2"));
        dataSet.setCircleRadius(5f);
        dataSet.setDrawValues(false);

        LineData lineData = new LineData(dataSet);
        chart.setData(lineData);

        Description desc = new Description();
        desc.setText("Improvement Over Time");
        chart.setDescription(desc);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(Color.BLACK);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(dates));

        YAxis yAxis = chart.getAxisLeft();
        yAxis.setAxisMinimum(0f);
        yAxis.setAxisMaximum(100f);
        yAxis.setTextColor(Color.BLACK);
        chart.getAxisRight().setEnabled(false);

        chart.animateX(1000);
        chart.invalidate(); // refresh
    }

    private void resetPerformanceData() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Reset Performance Data")
                .setMessage("Are you sure you want to delete all performance records?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    getSharedPreferences("quiz_performance", MODE_PRIVATE)
                            .edit()
                            .clear()
                            .apply();
                    chart.clear();
                    tvSummary.setText("All performance data has been reset.");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLeaderboard() {
        android.content.SharedPreferences prefs = getSharedPreferences("quiz_leaderboard", MODE_PRIVATE);
        java.util.Map<String, ?> allEntries = prefs.getAll();
        java.util.List<java.util.Map.Entry<String, ?>> sortedList = new java.util.ArrayList<>(allEntries.entrySet());
        java.util.Collections.sort(sortedList, (a, b) -> {
            int countA = 0;
            float scoreA = 0;
            int countB = 0;
            float scoreB = 0;

            // Parse User A
            Object valA = a.getValue();
            if (valA instanceof Integer) {
                countA = (Integer) valA;
            } else if (valA instanceof String) {
                try {
                    String[] parts = ((String) valA).split("\\|");
                    countA = Integer.parseInt(parts[0]);
                    scoreA = Float.parseFloat(parts[1]);
                } catch (Exception e) {}
            }

            // Parse User B
            Object valB = b.getValue();
            if (valB instanceof Integer) {
                countB = (Integer) valB;
            } else if (valB instanceof String) {
                try {
                    String[] parts = ((String) valB).split("\\|");
                    countB = Integer.parseInt(parts[0]);
                    scoreB = Float.parseFloat(parts[1]);
                } catch (Exception e) {}
            }

            // Compare Counts (Descending)
            int countComparison = Integer.compare(countB, countA);
            if (countComparison != 0) return countComparison;

            // Compare Average = tie breaker
            float avgA = (countA > 0) ? (scoreA / countA) : 0f;
            float avgB = (countB > 0) ? (scoreB / countB) : 0f;
            return Float.compare(avgB, avgA);
        });

        // Display Text
        StringBuilder sb = new StringBuilder();
        int rank = 1;

        for (java.util.Map.Entry<String, ?> entry : sortedList) {
            String key = entry.getKey();
            Object value = entry.getValue();

            int count = 0;
            float average = 0;

            try {
                if (value instanceof Integer) {
                    count = (Integer) value;
                    average = 0f;
                } else if (value instanceof String) {
                    String[] parts = ((String) value).split("\\|");
                    count = Integer.parseInt(parts[0]);
                    float totalScore = Float.parseFloat(parts[1]);
                    average = (count > 0) ? (totalScore / count) : 0f;
                }
            } catch (Exception e) {
                continue;
            }

            String displayName = key.substring(0, 1).toUpperCase() + key.substring(1);

            sb.append(rank).append(". ").append(displayName)
                    .append("\n    Taken: ").append(count)
                    .append("  |  Avg: ").append(String.format("%.1f", average)).append("%\n\n");

            rank++;
        }

        if (sortedList.isEmpty()) sb.append("No records found, Sir.");

        // Create Scrollable View
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        android.widget.TextView textView = new android.widget.TextView(this);
        textView.setText(sb.toString());
        textView.setPadding(50, 40, 50, 40);
        textView.setTextSize(16);
        textView.setTextColor(android.graphics.Color.BLACK);
        scrollView.addView(textView);

        // Dialog
        new android.app.AlertDialog.Builder(this)
                .setTitle("Leaderboard (Ranked)")
                .setView(scrollView)
                .setPositiveButton("Close", null) // Existing Close button
                .setNegativeButton("Clear Leaderboard", (dialog, which) -> {

                    new android.app.AlertDialog.Builder(this)
                            .setTitle("Confirm Deletion")
                            .setMessage("Are you sure you want to wipe the entire leaderboard? This cannot be undone.")
                            .setPositiveButton("Yes, Clear It", (confirmDialog, confirmWhich) -> {
                                getSharedPreferences("quiz_leaderboard", MODE_PRIVATE)
                                        .edit()
                                        .clear()
                                        .apply();

                                android.widget.Toast.makeText(this, "Leaderboard cleared successfully.", android.widget.Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Cancel", null) // Abort deletion
                            .show();
                })
                .show();
    }
}
