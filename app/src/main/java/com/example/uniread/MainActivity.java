package com.example.uniread;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.Editable;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.UnderlineSpan;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import androidx.appcompat.app.AlertDialog;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text; // Required for Confidence Check
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.canhub.cropper.CropImageView;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.*;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "UniReadHistory";
    private static final String KEY_HISTORY = "search_history";
    private static final int MAX_HISTORY_SIZE = 10;
    private List<String> searchHistory = new ArrayList<>();
    private ArrayAdapter<String> historyAdapter;


    private static final int REQ_PERMISSIONS = 42;
    private static final float CONFIDENCE_THRESHOLD = 0.9f; //90% confidence required to skip grammar

    // Networking Client
    private OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();


    private EditText etSearchWord, tvOcrText;
    private TextView tvDictionaryResult;
    private Spinner spinnerTtsType, spinnerElevenVoices, spinnerSpeed;
    private ProgressBar progressLoading;
    private Button btnStartQuiz, btnSelectImage;
    private Button btnPlay, btnPause, btnResume, btnStop;
    private ActivityResultLauncher<CropImageContractOptions> cropImageLauncher;
    private String lastOcrText = "";

    // TTS & Audio
    private TextToSpeech tts;
    private MediaPlayerWrapper elevenWrapper;
    private float currentSpeechRate = 1.0f;
    private int ttsCurrentCharIndex = 0;
    private String ttsText = "";
    private boolean isTtsPaused = false;

    // ElevenLabs API
    private String[] elevenApiKeys;
    private int currentApiKeyIndex = 0;
    private final List<String> voiceNames = new ArrayList<>();
    private final List<String> voiceIds = new ArrayList<>();
    private ArrayAdapter<String> voiceAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        historyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, searchHistory);

        loadSearchHistory();
        initializeKeys();
        initializeViews();
        setupSpinners();
        setupAudioSystem();
        setupImagePicker();
        setupButtons();
        showInstructionsDialog();
    }

    private void initializeKeys() {
        elevenApiKeys = new String[]{
                getString(R.string.eleven_api_key_1),
                getString(R.string.eleven_api_key_2),
                getString(R.string.eleven_api_key_3)
        };
    }

    private void initializeViews() {
        btnStartQuiz = findViewById(R.id.btnStartQuiz);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        etSearchWord = findViewById(R.id.etSearchWord);
        tvDictionaryResult = findViewById(R.id.tvDictionaryResult);
        tvOcrText = findViewById(R.id.tvOcrText);
        spinnerTtsType = findViewById(R.id.spinnerTtsType);
        spinnerElevenVoices = findViewById(R.id.spinnerElevenVoices);
        spinnerSpeed = findViewById(R.id.spinnerSpeed);
        progressLoading = findViewById(R.id.progressLoading);
        btnPlay = findViewById(R.id.btnPlay);
        btnPause = findViewById(R.id.btnPause);
        btnResume = findViewById(R.id.btnResume);
        btnStop = findViewById(R.id.btnStop);

        // Configure Text Box
        enableLongPressForSpans(tvOcrText);
        tvOcrText.setTextIsSelectable(false);
        tvOcrText.setLongClickable(false);
        tvOcrText.setMovementMethod(LinkMovementMethod.getInstance());

        // Sync text variable
        tvOcrText.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                lastOcrText = s.toString();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }


    private void setupSpinners() {
        // TTS Type Spinner
        ArrayAdapter<String> ttsTypeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Normal TTS", "ElevenLabs TTS"});
        spinnerTtsType.setAdapter(ttsTypeAdapter);

        // ElevenLabs Voice Spinner
        voiceAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, voiceNames);
        spinnerElevenVoices.setAdapter(voiceAdapter);
        spinnerElevenVoices.setVisibility(View.GONE);

        // Speed Spinner
        String[] speedOptions = {"0.5x", "0.75x", "1.0x", "1.25x", "1.5x", "2.0x"};
        ArrayAdapter<String> speedAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, speedOptions);
        spinnerSpeed.setAdapter(speedAdapter);
        spinnerSpeed.setSelection(2); // Default 1.0x

        // Listeners
        spinnerSpeed.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                try {
                    currentSpeechRate = Float.parseFloat(speedOptions[position].replace("x", ""));
                    if (tts != null) tts.setSpeechRate(currentSpeechRate);
                    if (elevenWrapper != null) elevenWrapper.setSpeed(currentSpeechRate);
                } catch (NumberFormatException e) { currentSpeechRate = 1.0f; }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerTtsType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spinnerTtsType.getSelectedItem().toString().startsWith("ElevenLabs")) {
                    spinnerElevenVoices.setVisibility(View.VISIBLE);
                    fetchElevenLabsVoices();
                } else {
                    spinnerElevenVoices.setVisibility(View.GONE);
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupAudioSystem() {
        // Normal TTS
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                tts.setSpeechRate(currentSpeechRate);
            }
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String utteranceId) {}
            @Override public void onDone(String utteranceId) {}
            @Override public void onError(String utteranceId) {}
            @Override public void onRangeStart(String utteranceId, int start, int end, int frame) {
                ttsCurrentCharIndex = start;
            }
        });

        // ElevenLabs Wrapper
        elevenWrapper = new MediaPlayerWrapper();
    }

    private void setupImagePicker() {
        cropImageLauncher = registerForActivityResult(
                new CropImageContract(),
                result -> {
                    if (result.isSuccessful()) {
                        String filePath = result.getUriFilePath(getApplicationContext(), true);
                        if (filePath != null) {
                            // SHOW LOADING SPINNER
                            if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);

                            // MAGE LOADING IN A BACKGROUND THREAD
                            new Thread(() -> {
                                try {
                                    // Decode the cropped image
                                    Bitmap original = android.graphics.BitmapFactory.decodeFile(filePath);

                                    // BACK TO MAIN THREAD TO RUN OCR
                                    runOnUiThread(() -> {
                                        if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                                        // Pass the ORIGINAL bitmap directly to ML Kit
                                        runMlKitOcr(original);
                                    });

                                } catch (Exception e) {
                                    runOnUiThread(() -> {
                                        if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                                        Toast.makeText(MainActivity.this, "Image Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    });
                                }
                            }).start();
                        }
                    } else {
                        Exception error = result.getError();
                        if (error != null) {
                            Toast.makeText(this, "Image selection failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    private void loadSearchHistory() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_HISTORY, null);

        searchHistory.clear();
        if (json != null) {
            try {
                JsonArray array = JsonParser.parseString(json).getAsJsonArray();
                for (JsonElement e : array) {
                    searchHistory.add(e.getAsString());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void saveSearchToHistory(String word) {
        if (word == null || word.trim().isEmpty()) return;

        // Recents
        searchHistory.remove(word);
        searchHistory.add(0, word);

        // Trim list
        if (searchHistory.size() > MAX_HISTORY_SIZE) {
            searchHistory = searchHistory.subList(0, MAX_HISTORY_SIZE);
        }

        // Save to SharedPreferences
        JsonArray array = new JsonArray();
        for (String s : searchHistory) array.add(s);

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_HISTORY, array.toString())
                .apply();

        if (historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
        }
    }

    private void setupButtons() {
        btnStartQuiz.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, NameInputActivity.class);
            startActivity(intent);
            finish();
        });
        btnSelectImage.setOnClickListener(v -> {
            if (!hasPermissions()) requestPermissions();
            else openChooser();
        });
        btnPlay.setOnClickListener(v -> playText());
        btnPause.setOnClickListener(v -> pauseText());
        btnResume.setOnClickListener(v -> resumeText());
        btnStop.setOnClickListener(v -> stopText());

        etSearchWord.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                String w = etSearchWord.getText().toString().trim();
                if (!w.isEmpty()) {
                    saveSearchToHistory(w);
                    lookupWord(w, true);
                }
                return true;
            }
            return false;
        });

        tvOcrText.setOnLongClickListener(v -> {
            String text = tvOcrText.getText().toString();
            if (!text.isEmpty()) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("OCR Text", text));
                Toast.makeText(this, "Text copied", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }

    private void showInstructionsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Welcome to UniRead!")
                .setMessage("Here is how to use the app:\n\n" +
                        "Dictionary Search: Search a word to find its definition, also can be used if trying to find meaning in the Image Scan output. \n\n" +
                        "Scan Image: Pick an image or take a photo to scan text by tapping the capture button below.\n\n" +
                        "Definitions: Tap on any word three times to see and know its meaning.\n\n" +
                        "Text to Speech: Text-to-Spech can be switched from normal to ElevenLabs. But ElevenLabs only has limited uses. and both of them can be changed based on speed. \n\n" +
                        "Yellow Text: These are grammar corrections. \n\n" +
                        "Quiz: You can take a quiz by tapping the button beside capture and test your progress. \n\n" +
                        "Audio: Use the buttons at the bottom to listen to the text.")
                .setPositiveButton("Let's Start", (dialog, which) -> dialog.dismiss())
                .setCancelable(false)
                .show();
    }

    private void runMlKitOcr(Bitmap bitmap) {
        //UPSCALE THE IMAGE
        Bitmap processedBitmap = upscaleImage(bitmap);

        InputImage image = InputImage.fromBitmap(processedBitmap, 0);
        com.google.mlkit.vision.text.TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    String extracted = result.getText();
                    if (extracted == null || extracted.trim().isEmpty()) {
                        tvOcrText.setText("(no text found)");
                        lastOcrText = "";
                    } else {
                        String cleaned = cleanOcrText(extracted);

                        if (isHighConfidence(result)) {
                            setClickableText(cleaned);
                            Toast.makeText(this, "High Accuracy: Grammar check skipped.", Toast.LENGTH_SHORT).show();
                        } else {
                            correctGrammar(cleaned);
                            Toast.makeText(this, "Refining text with Grammar Check...", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    tvOcrText.setText("OCR failed: " + e.getMessage());
                    lastOcrText = "";
                });
    }

    // Helper logic to detect wide text
    private boolean isWideText(String line) {
        if (!line.contains(" ")) return false;
        String[] parts = line.split(" ");
        int singleCharCount = 0;

        for (String part : parts) {
            // Count words that are just 1 letter long
            if (part.length() == 1 || (part.length() == 2 && !Character.isLetterOrDigit(part.charAt(1)))) {
                singleCharCount++;
            }
        }
        // If more than 50% of the line is single letters, treat it as Wide Text
        return (float) singleCharCount / parts.length > 0.5;
    }
    private boolean isHighConfidence(Text result) {
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                for (Text.Element element : line.getElements()) {
                    Float confidence = element.getConfidence();
                    // If confidence is low
                    if (confidence != null && confidence < CONFIDENCE_THRESHOLD) {
                        String word = element.getText();
                        if (!isLocalProperNoun(word)) {
                            return false;
                        }
                    }
                }
            }
        }
        return true; // All words passed
    }
    private boolean isLocalProperNoun(String word) {
        List<String> trustedWords = new ArrayList<>();
        trustedWords.add("Corpuz");
        trustedWords.add("Calamba");
        trustedWords.add("Uniread");
        trustedWords.add("Genesse");

        return trustedWords.contains(word);
    }

    private String cleanOcrText(String rawText) {
        if (rawText == null) return "";

        String trimmed = rawText.trim();

        String hyphenFixed = trimmed.replaceAll("-\\n", "");

        String temp = hyphenFixed.replaceAll("\\n\\n+", "###PARAGRAPH###");

        temp = temp.replaceAll("\\n", " ");

        String finalCleaned = temp.replaceAll("###PARAGRAPH###", "\n\n");

        return finalCleaned.replaceAll(" +", " ").trim();
    }


    private Bitmap upscaleImage(Bitmap original) {
        int width = original.getWidth();
        int height = original.getHeight();
        float scaleFactor = 2.0f;
        int newWidth = (int) (width * scaleFactor);
        int newHeight = (int) (height * scaleFactor);

        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
    private void setClickableText(String text) {
        lastOcrText = text;
        tvOcrText.setText(text);
        SpannableString ss = new SpannableString(text);
        String[] words = text.split("\\s+");
        int idx = 0;
        for (String w : words) {
            int start = text.indexOf(w, idx);
            if (start >= 0) {
                int end = start + w.length();
                final String word = w.replaceAll("[^a-zA-Z]", "");
                ss.setSpan(new ClickableSpan() {
                    private long lastClickTime = 0;
                    @Override
                    public void onClick(@NonNull View v) {
                        long now = System.currentTimeMillis();
                        if (now - lastClickTime < 600) lookupWord(word, false);
                        lastClickTime = now;
                    }
                }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                idx = end;
            }
        }
        tvOcrText.setText(ss);
    }
    private void correctGrammar(String inputText) {
        String url = "https://api.languagetoolplus.com/v2/check";
        RequestBody body = new FormBody.Builder().add("text", inputText).add("language", "en-US").build();
        Request request = new Request.Builder().url(url).post(body).build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> {
                    setClickableText(inputText); // Fallback to original text
                    Toast.makeText(MainActivity.this, "Grammar check failed, showing raw text.", Toast.LENGTH_SHORT).show();
                });
            }
            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() -> setClickableText(inputText));
                    return;
                }
                try {
                    String resp = response.body().string();
                    JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

                    // CALLING THE NEW HIGHLIGHTING METHOD
                    SpannableString finalSpannable = applyCorrectionsWithHighlight(inputText, root);

                    runOnUiThread(() -> {
                        lastOcrText = finalSpannable.toString(); // Sync raw text for TTS
                        tvOcrText.setText(finalSpannable);
                        tvOcrText.setMovementMethod(LinkMovementMethod.getInstance());
                    });
                } catch (Exception ex) {
                    runOnUiThread(() -> setClickableText(inputText));
                }
            }
        });
    }
    private SpannableString applyCorrectionsWithHighlight(String original, JsonObject root) {
        StringBuilder correctedBuilder = new StringBuilder(original);
        List<int[]> highlightRanges = new ArrayList<>(); // To store start/end of replacements

        if (root.has("matches")) {
            JsonArray matches = root.getAsJsonArray("matches");
            int offsetShift = 0;

            for (JsonElement mEl : matches) {
                JsonObject match = mEl.getAsJsonObject();
                if (match.has("replacements") && match.getAsJsonArray("replacements").size() > 0) {

                    int originalOffset = match.get("offset").getAsInt();
                    int length = match.get("length").getAsInt();
                    int currentOffset = originalOffset + offsetShift;

                    String replacement = match.getAsJsonArray("replacements").get(0).getAsJsonObject().get("value").getAsString();
                    correctedBuilder.replace(currentOffset, currentOffset + length, replacement);
                    highlightRanges.add(new int[]{currentOffset, currentOffset + replacement.length()});
                    offsetShift += replacement.length() - length;
                }
            }
        }

        SpannableString spannable = new SpannableString(correctedBuilder.toString());
        for (int[] range : highlightRanges) {
            spannable.setSpan(new android.text.style.BackgroundColorSpan(Color.YELLOW),
                    range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        //ClickableSpans
        String finalStr = spannable.toString();
        String[] words = finalStr.split("\\s+");
        int idx = 0;
        for (String w : words) {
            int start = finalStr.indexOf(w, idx);
            if (start >= 0) {
                int end = start + w.length();
                final String cleanWord = w.replaceAll("[^a-zA-Z]", "");

                spannable.setSpan(new ClickableSpan() {
                    private long lastClickTime = 0;
                    @Override
                    public void onClick(@NonNull View v) {
                        long now = System.currentTimeMillis();
                        if (now - lastClickTime < 600) lookupWord(cleanWord, false);
                        lastClickTime = now;
                    }
                }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                idx = end;
            }
        }

        return spannable;
    }

    private void lookupWord(String word, boolean fromSearch) {
        String learnersUrl = "https://www.dictionaryapi.com/api/v3/references/learners/json/" + Uri.encode(word) + "?key=" + getString(R.string.webster_learners_key);
        lookupFromWebster(word, learnersUrl, fromSearch, true);
    }
    private void lookupFromWebster(String word, String url, boolean fromSearch, boolean tryIntermediateNext) {
        Request req = new Request.Builder().url(url).build();
        httpClient.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call c, @NonNull IOException e) {
                if (tryIntermediateNext) {
                    String interUrl = "https://www.dictionaryapi.com/api/v3/references/intermediate/json/" + Uri.encode(word) + "?key=" + getString(R.string.webster_intermediate_key);
                    lookupFromWebster(word, interUrl, fromSearch, false);
                } else lookupFallback(word, fromSearch);
            }
            @Override public void onResponse(@NonNull Call c, @NonNull Response r) throws IOException {
                if (!r.isSuccessful() || r.body() == null) {
                    if (tryIntermediateNext) {
                        String interUrl = "https://www.dictionaryapi.com/api/v3/references/intermediate/json/" + Uri.encode(word) + "?key=" + getString(R.string.webster_intermediate_key);
                        lookupFromWebster(word, interUrl, fromSearch, false);
                    } else lookupFallback(word, fromSearch);
                    return;
                }
                try {
                    String body = r.body().string();
                    JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
                    if (arr.size() == 0 || !arr.get(0).isJsonObject()) {
                        if (tryIntermediateNext) {
                            String interUrl = "https://www.dictionaryapi.com/api/v3/references/intermediate/json/" + Uri.encode(word) + "?key=" + getString(R.string.webster_intermediate_key);
                            lookupFromWebster(word, interUrl, fromSearch, false);
                        } else lookupFallback(word, fromSearch);
                        return;
                    }
                    JsonObject first = arr.get(0).getAsJsonObject();
                    String partOfSpeech = first.has("fl") ? first.get("fl").getAsString() : "";
                    StringBuilder sb = new StringBuilder();
                    if (first.has("shortdef")) {
                        JsonArray defs = first.get("shortdef").getAsJsonArray();
                        for (int i = 0; i < defs.size(); i++) sb.append("  ").append(i + 1).append(". ").append(defs.get(i).getAsString()).append("\n");
                    }
                    String result = (partOfSpeech.isEmpty() ? "" : partOfSpeech + ":\n") + sb.toString().trim();
// Inside lookupFromWebster -> onResponse -> runOnUiThread
                    runOnUiThread(() -> {
                        // Show results in the bottom sheet for both search and tap [cite: 136, 149]
                        showMeaningBottomSheet(word, result);

                        // If it was a manual search, clear the search field
                        if (fromSearch) {
                            etSearchWord.setText("");
                            tvDictionaryResult.setVisibility(View.GONE);
                        }
                    });
                } catch (Exception ex) { lookupFallback(word, fromSearch); }
            }
        });
    }

    private void lookupFallback(String word, boolean fromSearch) {
        // Fallback to Free Dictionary API
        String url = "https://api.dictionaryapi.dev/api/v2/entries/en/" + Uri.encode(word);
        httpClient.newCall(new Request.Builder().url(url).build()).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call c, @NonNull IOException e) {
                runOnUiThread(() -> showMeaningBottomSheet(word, "Error: " + e.getMessage()));
            }
            @Override public void onResponse(@NonNull Call c, @NonNull Response r) throws IOException {
                if (!r.isSuccessful()) {
                    runOnUiThread(() -> showMeaningBottomSheet(word, "No definition found."));
                    return;
                }
                try {
                    JsonArray arr = JsonParser.parseString(r.body().string()).getAsJsonArray();
                    JsonObject first = arr.get(0).getAsJsonObject();
                    StringBuilder sb = new StringBuilder();
                    for (JsonElement m : first.getAsJsonArray("meanings")) {
                        JsonObject mo = m.getAsJsonObject();
                        sb.append(mo.get("partOfSpeech").getAsString()).append(":\n");
                        JsonArray defs = mo.getAsJsonArray("definitions");
                        for (int i = 0; i < defs.size(); i++) sb.append("  ").append(i + 1).append(". ").append(defs.get(i).getAsJsonObject().get("definition").getAsString()).append("\n");
                        sb.append("\n");
                    }
                    String result = sb.toString().trim();
                    runOnUiThread(() -> {
                        if (fromSearch) { tvDictionaryResult.setText(result); tvDictionaryResult.setVisibility(View.VISIBLE); }
                        else showMeaningBottomSheet(word, result);
                    });
                } catch (Exception e) { runOnUiThread(() -> showMeaningBottomSheet(word, "Parse error")); }
            }
        });
    }

    private void showMeaningBottomSheet(String word, String meaning) {
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_meaning, null);
        ((TextView) view.findViewById(R.id.tvWord)).setText(word);
        ((TextView) view.findViewById(R.id.tvMeaning)).setText(meaning);
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(view);
        dialog.show();
    }

    private void playText() {
        if (lastOcrText.trim().isEmpty()) { Toast.makeText(this, "No text to read", Toast.LENGTH_SHORT).show(); return; }

        if (spinnerTtsType.getSelectedItem().toString().startsWith("Normal")) {
            if (tts != null) {
                ttsText = lastOcrText;
                ttsCurrentCharIndex = 0;
                isTtsPaused = false;
                tts.speak(ttsText, TextToSpeech.QUEUE_FLUSH, null, "UTTERANCE_ID");
            }
        } else {
            callElevenLabsTtsAndPlay(lastOcrText);
        }
    }

    private void pauseText() {
        if (tts != null && tts.isSpeaking()) { isTtsPaused = true; tts.stop(); }
        else elevenWrapper.pause();
    }

    private void resumeText() {
        if (isTtsPaused && ttsText != null && !ttsText.isEmpty()) {
            isTtsPaused = false;
            tts.speak(ttsText.substring(ttsCurrentCharIndex), TextToSpeech.QUEUE_FLUSH, null, "UTTERANCE_ID");
        } else {
            elevenWrapper.resume();
        }
    }

    private void stopText() {
        if (tts != null) { tts.stop(); ttsCurrentCharIndex = 0; isTtsPaused = false; }
        elevenWrapper.stop();
    }

    private void fetchElevenLabsVoices() {
        progressLoading.setVisibility(View.VISIBLE);
        Request request = new Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices")
                .addHeader("xi-api-key", elevenApiKeys[currentApiKeyIndex])
                .get().build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> { progressLoading.setVisibility(View.GONE); Toast.makeText(MainActivity.this, "Voice fetch failed", Toast.LENGTH_SHORT).show(); });
            }
            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                runOnUiThread(() -> progressLoading.setVisibility(View.GONE));
                if (!response.isSuccessful()) {
                    if (response.code() == 401 || response.code() == 429) {
                        currentApiKeyIndex = (currentApiKeyIndex + 1) % elevenApiKeys.length;
                        fetchElevenLabsVoices(); // Retry with next key
                    }
                    return;
                }
                try {
                    JsonObject root = JsonParser.parseString(response.body().string()).getAsJsonObject();
                    JsonArray voices = root.getAsJsonArray("voices");
                    voiceNames.clear(); voiceIds.clear();
                    for (JsonElement el : voices) {
                        JsonObject v = el.getAsJsonObject();
                        voiceNames.add(v.get("name").getAsString());
                        voiceIds.add(v.get("voice_id").getAsString());
                    }
                    runOnUiThread(() -> voiceAdapter.notifyDataSetChanged());
                } catch (Exception e) {}
            }
        });
    }

    private void callElevenLabsTtsAndPlay(String text) {
        if (voiceIds.isEmpty()) return;
        int selectedIndex = spinnerElevenVoices.getSelectedItemPosition();
        if (selectedIndex < 0) return;

        String voiceId = voiceIds.get(selectedIndex);
        String url = "https://api.elevenlabs.io/v1/text-to-speech/" + voiceId;

        JsonObject json = new JsonObject();
        json.addProperty("text", text);
        json.addProperty("model_id", "eleven_multilingual_v2");
        RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());

        Request request = new Request.Builder().url(url)
                .addHeader("xi-api-key", elevenApiKeys[currentApiKeyIndex])
                .post(body).build();

        runOnUiThread(() -> progressLoading.setVisibility(View.VISIBLE));
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> progressLoading.setVisibility(View.GONE));
            }
            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                runOnUiThread(() -> progressLoading.setVisibility(View.GONE));
                if (response.isSuccessful()) {
                    File tempFile = new File(getCacheDir(), UUID.randomUUID().toString() + ".mp3");
                    try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                        fos.write(response.body().bytes());
                    }
                    runOnUiThread(() -> {
                        elevenWrapper.play(tempFile.getAbsolutePath());
                        elevenWrapper.setSpeed(currentSpeechRate);
                    });
                }
            }
        });
    }

    private void enableLongPressForSpans(EditText editText) {
        final GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public void onLongPress(MotionEvent e) {
                int offset = getOffsetForPosition(editText, e);
                if (offset != -1) {
                    ClickableSpan[] spans = ((Spannable) editText.getText()).getSpans(offset, offset, ClickableSpan.class);
                    if (spans.length > 0) spans[0].onClick(editText);
                }
            }
        });
        editText.setOnTouchListener((v, event) -> { gestureDetector.onTouchEvent(event); return false; });
    }

    private int getOffsetForPosition(EditText editText, MotionEvent event) {
        int x = (int) event.getX();
        int y = (int) event.getY();
        x -= editText.getTotalPaddingLeft();
        y -= editText.getTotalPaddingTop();
        x += editText.getScrollX();
        y += editText.getScrollY();
        Layout layout = editText.getLayout();
        if (layout == null) return -1;
        int line = layout.getLineForVertical(y);
        return layout.getOffsetForHorizontal(line, x);
    }

    private boolean hasPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestPermissions() {
        String[] perms = (android.os.Build.VERSION.SDK_INT >= 33) ?
                new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES} :
                new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE};
        ActivityCompat.requestPermissions(this, perms, REQ_PERMISSIONS);
    }

    private void openChooser() {
        CropImageOptions options = new CropImageOptions();

        options.imageSourceIncludeGallery = true;
        options.imageSourceIncludeCamera = true;

        // Toolbar Colors
        options.toolbarColor = Color.parseColor("#311779"); // White background
        options.toolbarTitleColor = Color.parseColor("#FFFFFF"); // Black text
        options.activityMenuIconColor = Color.parseColor("#FFFFFF"); // Black Buttons
        options.activityTitle = "Crop Text";

        options.initialCropWindowPaddingRatio = 0.1f; // Padding
        options.guidelines = CropImageView.Guidelines.ON;

        // Launch the cropper
        CropImageContractOptions contractOptions = new CropImageContractOptions(null, options);
        cropImageLauncher.launch(contractOptions);
    }


    private static class MediaPlayerWrapper {
        private android.media.MediaPlayer mediaPlayer;
        private boolean isPaused = false;
        private int pausePosition = 0;

        public void play(String filePath) {
            stop();
            mediaPlayer = new android.media.MediaPlayer();
            try {
                mediaPlayer.setDataSource(filePath);
                mediaPlayer.prepare();
                mediaPlayer.start();
                isPaused = false;
            } catch (IOException e) { e.printStackTrace(); }
        }

        public void setSpeed(float speed) {
            if (mediaPlayer != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                try {
                    android.media.PlaybackParams params = mediaPlayer.getPlaybackParams();
                    if (params == null) params = new android.media.PlaybackParams();
                    params.setSpeed(speed);
                    mediaPlayer.setPlaybackParams(params);
                } catch (Exception e) {}
            }
        }

        public void pause() {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                pausePosition = mediaPlayer.getCurrentPosition();
                mediaPlayer.pause();
                isPaused = true;
            }
        }

        public void resume() {
            if (mediaPlayer != null && isPaused) {
                mediaPlayer.seekTo(pausePosition);
                mediaPlayer.start();
                isPaused = false;
            }
        }

        public void stop() {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
                isPaused = false;
            }
        }

        public void release() {
            if (mediaPlayer != null) { mediaPlayer.release(); mediaPlayer = null; }
        }
    }
}