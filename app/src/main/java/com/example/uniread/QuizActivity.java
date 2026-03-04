package com.example.uniread;

import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QuizActivity extends AppCompatActivity {
    private String currentUserName;

    private Button btnBackQuiz1;
    private TextView tvQuestion, tvTimer, tvProgress;
    private Button btnOption1, btnOption2, btnOption3, btnOption4;
    private ProgressBar progressTimer;

    private MediaPlayer correctSound, wrongSound;
    private Handler handler = new Handler();

    private static final int TIME_LIMIT = 30;
    private int timeLeft = TIME_LIMIT;
    private CountDownTimer timer;

    private List<Question> questionList;
    private int currentQuestion = 0;
    private int score = 0;


    private static class Question {
        String question;
        String[] options;
        String correctAnswer;

        Question(String question, String[] options, String correctAnswer) {
            this.question = question;
            this.options = options;
            this.correctAnswer = correctAnswer;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        currentUserName = getIntent().getStringExtra("USER_NAME");

        setContentView(R.layout.activity_quiz);

        btnBackQuiz1 = findViewById(R.id.btnBackQuiz);
        tvQuestion = findViewById(R.id.tvQuestion);
        tvTimer = findViewById(R.id.tvTimer);
        tvProgress = findViewById(R.id.tvProgress);
        btnOption1 = findViewById(R.id.btnOption1);
        btnOption2 = findViewById(R.id.btnOption2);
        btnOption3 = findViewById(R.id.btnOption3);
        btnOption4 = findViewById(R.id.btnOption4);
        progressTimer = findViewById(R.id.progressTimer);

        // SFX BUTTON
        correctSound = MediaPlayer.create(this, R.raw.correct);
        wrongSound = MediaPlayer.create(this, R.raw.wrong);

        initializeQuestions();

        // SHUFFLE QUESTIONS
        Collections.shuffle(questionList);
        if (questionList.size() > 5) {
            questionList = questionList.subList(0, 5);
        }

        loadQuestion();

        btnOption1.setOnClickListener(v -> answerSelected(btnOption1));
        btnOption2.setOnClickListener(v -> answerSelected(btnOption2));
        btnOption3.setOnClickListener(v -> answerSelected(btnOption3));
        btnOption4.setOnClickListener(v -> answerSelected(btnOption4));

        btnBackQuiz1.setOnClickListener(v -> {
            Intent intent = new Intent(QuizActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void initializeQuestions() {
        questionList = new ArrayList<>();

        // Literary Terms & Text Structure
        questionList.add(new Question("Who is the person telling the story?", new String[]{"Author", "Protagonist", "Narrator", "Editor"}, "Narrator"));
        questionList.add(new Question("What is the main message or lesson of a story called?", new String[]{"Plot", "Theme", "Setting", "Conflict"}, "Theme"));
        questionList.add(new Question("Which character opposes the protagonist?", new String[]{"Hero", "Antagonist", "Sidekick", "Narrator"}, "Antagonist"));
        questionList.add(new Question("A struggle between opposing forces is called:", new String[]{"Climax", "Conflict", "Resolution", "Theme"}, "Conflict"));
        questionList.add(new Question("What do we call a hint about what will happen later in the story?", new String[]{"Flashback", "Foreshadowing", "Irony", "Symbolism"}, "Foreshadowing"));
        questionList.add(new Question("A group of lines in a poem is called a:", new String[]{"Paragraph", "Stanza", "Chapter", "Verse"}, "Stanza"));
        questionList.add(new Question("Which genre involves stories about science and technology of the future?", new String[]{"Fantasy", "Science Fiction", "Mystery", "Biography"}, "Science Fiction"));
        questionList.add(new Question("What is the most exciting point or turning point in a story?", new String[]{"Exposition", "Rising Action", "Climax", "Resolution"}, "Climax"));
        questionList.add(new Question("A story written about a person's life by that same person is a:", new String[]{"Biography", "Autobiography", "Fable", "Myth"}, "Autobiography"));
        questionList.add(new Question("What is the time and place where a story occurs?", new String[]{"Plot", "Setting", "Context", "Atmosphere"}, "Setting"));
        questionList.add(new Question("The feeling or atmosphere a writer creates for the reader is:", new String[]{"Tone", "Mood", "Style", "Voice"}, "Mood"));
        questionList.add(new Question("A narrator who is a character in the story and uses 'I' is:", new String[]{"First-person", "Second-person", "Third-person", "Omniscient"}, "First-person"));
        questionList.add(new Question("Which type of conflict is internal?", new String[]{"Man vs. Nature", "Man vs. Society", "Man vs. Self", "Man vs. Man"}, "Man vs. Self"));
        questionList.add(new Question("An object that represents a larger idea or feeling is a:", new String[]{"Simile", "Symbol", "Setting", "Stanza"}, "Symbol"));
        questionList.add(new Question("The part of the plot where the author introduces characters and setting is:", new String[]{"Rising Action", "Climax", "Exposition", "Resolution"}, "Exposition"));

        // Grammar & Mechanics
        questionList.add(new Question("Identify the adjective: 'The furious storm destroyed the hut.'", new String[]{"Storm", "Destroyed", "Furious", "Hut"}, "Furious"));
        questionList.add(new Question("Identify the adverb: 'She gracefully danced across the stage.'", new String[]{"Gracefully", "Danced", "Across", "Stage"}, "Gracefully"));
        questionList.add(new Question("Which word is a conjunction?", new String[]{"Run", "And", "Quickly", "Beautiful"}, "And"));
        questionList.add(new Question("Choose the correct verb: 'The group of students ___ waiting.'", new String[]{"is", "are", "were", "have"}, "is"));
        questionList.add(new Question("Which sentence uses correct capitalization?", new String[]{"i live in paris.", "I live in Paris.", "I Live In Paris.", "i live in Paris."}, "I live in Paris."));
        questionList.add(new Question("What is the plural form of 'Child'?", new String[]{"Childs", "Children", "Childrens", "Child's"}, "Children"));
        questionList.add(new Question("Which sentence is a compound sentence?", new String[]{"I ran home.", "I ran home, and I ate dinner.", "Running home, I ate.", "I ate."}, "I ran home, and I ate dinner."));
        questionList.add(new Question("Identify the preposition: 'The cat sat under the table.'", new String[]{"The", "Sat", "Under", "Table"}, "Under"));
        questionList.add(new Question("Which is a proper noun?", new String[]{"city", "London", "country", "village"}, "London"));
        questionList.add(new Question("Choose the correct pronoun: '___ went to the store.'", new String[]{"Him", "He", "His", "Himself"}, "He"));
        questionList.add(new Question("Identify the interjection: 'Wow! That was a close race.'", new String[]{"That", "Close", "Wow", "Race"}, "Wow"));
        questionList.add(new Question("What is the subject of the sentence: 'The curious cat climbed the fence.'", new String[]{"Cat", "Climbed", "Fence", "Curious"}, "Cat"));
        questionList.add(new Question("Which sentence is in the future tense?", new String[]{"I ran.", "I am running.", "I will run.", "I run."}, "I will run."));
        questionList.add(new Question("Identify the direct object: 'The student finished the 5-kilometer race.'", new String[]{"Student", "Finished", "Race", "Kilometer"}, "Race"));
        questionList.add(new Question("Choose the correct conjunction: 'I want to go, ___ I have to study.'", new String[]{"and", "but", "so", "or"}, "but"));


        // Vocabulary & Word Study
        questionList.add(new Question("What is a synonym for 'Diligent'?", new String[]{"Lazy", "Hardworking", "Careless", "Slow"}, "Hardworking"));
        questionList.add(new Question("What is an antonym for 'Genuine'?", new String[]{"Real", "Fake", "Authentic", "True"}, "Fake"));
        questionList.add(new Question("What does the prefix 'Re-' mean?", new String[]{"Before", "Again", "Not", "Under"}, "Again"));
        questionList.add(new Question("What does the root word 'Chron' refer to?", new String[]{"Water", "Time", "Light", "Life"}, "Time"));
        questionList.add(new Question("What is a synonym for 'Essential'?", new String[]{"Optional", "Necessary", "Useless", "Extra"}, "Necessary"));
        questionList.add(new Question("The word 'Benefit' means:", new String[]{"Advantage", "Disadvantage", "Loss", "Harm"}, "Advantage"));
        questionList.add(new Question("What does 'Analyze' mean?", new String[]{"To guess", "To examine in detail", "To ignore", "To write"}, "To examine in detail"));
        questionList.add(new Question("Choose the correct homophone: 'I need a ___ of paper.'", new String[]{"Peace", "Piece", "Pease", "Peice"}, "Piece"));
        questionList.add(new Question("What is an antonym for 'Scarce'?", new String[]{"Rare", "Abundant", "Few", "Limited"}, "Abundant"));
        questionList.add(new Question("The word 'Diverse' means:", new String[]{"Different or varied", "The same", "Boring", "Singular"}, "Different or varied"));
        questionList.add(new Question("What does the suffix '-ology' mean?", new String[]{"The study of", "One who does", "Without", "Full of"}, "The study of"));
        questionList.add(new Question("What does the root word 'Geo' refer to?", new String[]{"Life", "Earth", "Water", "Star"}, "Earth"));
        questionList.add(new Question("What does the prefix 'Bi-' mean?", new String[]{"One", "Two", "Three", "Many"}, "Two"));
        questionList.add(new Question("What is the meaning of the word 'Suffix'?", new String[]{"A word root", "A part added to the start", "A part added to the end", "A definition"}, "A part added to the end"));
        questionList.add(new Question("What is a synonym for 'Abundant'?", new String[]{"Plentiful", "Scarce", "Small", "Empty"}, "Plentiful"));

        // Figures of Speech
        questionList.add(new Question("What figure of speech is: 'The wind howled in the night'?", new String[]{"Simile", "Metaphor", "Personification", "Hyperbole"}, "Personification"));
        questionList.add(new Question("'He is a walking encyclopedia' is an example of:", new String[]{"Simile", "Metaphor", "Alliteration", "Idiom"}, "Metaphor"));
        questionList.add(new Question("Which is an example of a Simile?", new String[]{"Life is a dream", "As brave as a lion", "The stars danced", "Boom! Crash!"}, "As brave as a lion"));
        questionList.add(new Question("Extreme exaggeration is called:", new String[]{"Hyperbole", "Irony", "Metaphor", "Simile"}, "Hyperbole"));
        questionList.add(new Question("Words like 'Bang', 'Buzz', and 'Hiss' are examples of:", new String[]{"Alliteration", "Onomatopoeia", "Rhyme", "Idiom"}, "Onomatopoeia"));
        questionList.add(new Question("Repetition of starting sounds (e.g., 'Big Blue Ball') is:", new String[]{"Rhyme", "Alliteration", "Rhythm", "Tone"}, "Alliteration"));
        questionList.add(new Question("What does the idiom 'Break a leg' mean?", new String[]{"Get hurt", "Good luck", "Give up", "Run fast"}, "Good luck"));
        questionList.add(new Question("If something is a 'Piece of cake', it is:", new String[]{"Delicious", "Difficult", "Very easy", "Sweet"}, "Very easy"));
        questionList.add(new Question("To feel 'Under the weather' means:", new String[]{"To be wet", "To be sick", "To be outside", "To be happy"}, "To be sick"));
        questionList.add(new Question("'Deafening silence' is an example of:", new String[]{"Oxymoron", "Simile", "Fact", "Opinion"}, "Oxymoron"));

        // General Skills & Logic
        questionList.add(new Question("Which book would you use to find synonyms?", new String[]{"Dictionary", "Thesaurus", "Atlas", "Almanac"}, "Thesaurus"));
        questionList.add(new Question("Which statement is a Fact?", new String[]{"Blue is the best color.", "Water freezes at 0°C.", "Summer is fun.", "Pizza is tasty."}, "Water freezes at 0°C."));
        questionList.add(new Question("What does 'Chronological Order' mean?", new String[]{"Alphabetical order", "Order of time", "Order of importance", "Random order"}, "Order of time"));
        questionList.add(new Question("What is the purpose of a 'Glossary'?", new String[]{"To tell the story", "To list definitions", "To show maps", "To list chapters"}, "To list definitions"));
        questionList.add(new Question("To 'Summarize' means to:", new String[]{"Retell every detail", "State the main points", "Guess the ending", "Write a sequel"}, "State the main points"));
        questionList.add(new Question("What is the 'Moral' of a story?", new String[]{"The setting", "The lesson learned", "The funny part", "The ending"}, "The lesson learned"));
        questionList.add(new Question("Which resource shows maps?", new String[]{"Dictionary", "Atlas", "Thesaurus", "Novel"}, "Atlas"));
        questionList.add(new Question("In a plot diagram, what follows the Climax?", new String[]{"Exposition", "Rising Action", "Falling Action", "Conflict"}, "Falling Action"));
        questionList.add(new Question("What does 'Infer' mean?", new String[]{"To state directly", "To deduce from evidence", "To copy", "To speak loudly"}, "To deduce from evidence"));
        questionList.add(new Question("Which spelling is correct?", new String[]{"Recieve", "Receive", "Receeve", "Riceive"}, "Receive"));
        questionList.add(new Question("What is the antonym of 'Victory'?", new String[]{"Success", "Defeat", "Win", "Triumph"}, "Defeat"));

        // Research & Information Literacy
        questionList.add(new Question("Which of the following is a primary source?", new String[]{"Textbook", "Diary entry", "Encyclopedia", "Biography"}, "Diary entry"));
        questionList.add(new Question("To give credit to a source of information is to:", new String[]{"Cite", "Copy", "Plagiarize", "Summarize"}, "Cite"));
        questionList.add(new Question("A strong leaning for or against something is called:", new String[]{"Fact", "Opinion", "Bias", "Evidence"}, "Bias"));
        questionList.add(new Question("Which part of a book lists topics and page numbers at the end?", new String[]{"Table of Contents", "Glossary", "Index", "Title Page"}, "Index"));
        questionList.add(new Question("What is the main purpose of an 'Argumentative' essay?", new String[]{"To tell a story", "To explain a process", "To persuade the reader", "To describe a place"}, "To persuade the reader"));
    }
    private void loadQuestion() {
        if (currentQuestion >= questionList.size()) {
            showResultDialog();
            return;
        }

        Question q = questionList.get(currentQuestion);

        tvQuestion.setText(q.question);
        tvProgress.setText((currentQuestion + 1) + " / " + questionList.size());

        btnOption1.setText(q.options[0]);
        btnOption2.setText(q.options[1]);
        btnOption3.setText(q.options[2]);
        btnOption4.setText(q.options[3]);

        resetButtonColors(true);
        startTimer();
    }

    private void startTimer() {
        if (timer != null) timer.cancel();

        timeLeft = TIME_LIMIT;
        tvTimer.setText("Time: " + timeLeft + "s");
        progressTimer.setMax(TIME_LIMIT * 1000);
        progressTimer.setProgress(TIME_LIMIT * 1000);

        ObjectAnimator animator = ObjectAnimator.ofInt(progressTimer, "progress", TIME_LIMIT * 1000, 0);
        animator.setDuration(TIME_LIMIT * 1000L);
        animator.start();

        timer = new CountDownTimer(TIME_LIMIT * 1000L, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeft = (int) (millisUntilFinished / 1000);
                tvTimer.setText("Time: " + timeLeft + "s");

                if (timeLeft > 20) {
                    progressTimer.getProgressDrawable().setColorFilter(Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN);
                } else if (timeLeft > 10) {
                    progressTimer.getProgressDrawable().setColorFilter(Color.parseColor("#FFC107"), PorterDuff.Mode.SRC_IN);
                } else {
                    progressTimer.getProgressDrawable().setColorFilter(Color.parseColor("#F44336"), PorterDuff.Mode.SRC_IN);
                }
            }

            @RequiresApi(api = Build.VERSION_CODES.M)
            @Override
            public void onFinish() {
                tvTimer.setText("Time: 0s");
                progressTimer.setProgress(0);
                nextQuestion();
            }
        }.start();
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void answerSelected(Button selectedButton) {
        if (timer != null) timer.cancel();
        Question q = questionList.get(currentQuestion);
        String selectedText = selectedButton.getText().toString();

        resetButtonColors(false);

        if (selectedText.equals(q.correctAnswer)) {
            score++;
            // Green
            selectedButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50")));
            if (correctSound != null) correctSound.start();
        } else {
            // Apply red bg | incorrect
            selectedButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#F44336")));
            if (wrongSound != null) wrongSound.start();
            highlightCorrectAnswer(q.correctAnswer);
        }

        handler.postDelayed(this::nextQuestion, 1500);
    }

    private void highlightCorrectAnswer(String correctAnswer) {
        android.content.res.ColorStateList greenTint = android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50"));

        if (btnOption1.getText().toString().equals(correctAnswer)) btnOption1.setBackgroundTintList(greenTint);
        if (btnOption2.getText().toString().equals(correctAnswer)) btnOption2.setBackgroundTintList(greenTint);
        if (btnOption3.getText().toString().equals(correctAnswer)) btnOption3.setBackgroundTintList(greenTint);
        if (btnOption4.getText().toString().equals(correctAnswer)) btnOption4.setBackgroundTintList(greenTint);
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void resetButtonColors(boolean enable) {
        int defaultColor = getResources().getColor(R.color.button_default_color, null);
        android.content.res.ColorStateList defaultTint = android.content.res.ColorStateList.valueOf(defaultColor);

        btnOption1.setBackgroundTintList(defaultTint);
        btnOption2.setBackgroundTintList(defaultTint);
        btnOption3.setBackgroundTintList(defaultTint);
        btnOption4.setBackgroundTintList(defaultTint);

        btnOption1.setEnabled(enable);
        btnOption2.setEnabled(enable);
        btnOption3.setEnabled(enable);
        btnOption4.setEnabled(enable);
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void nextQuestion() {
        currentQuestion++;
        loadQuestion();
    }

    // Finish quizz
    @RequiresApi(api = Build.VERSION_CODES.M)
    private void showResultDialog() {
        if (timer != null) timer.cancel();

        saveQuizResult(score, questionList.size());

        String message;
        if (score == questionList.size()) {
            message = "Excellent! Perfect score!";
        } else if (score >= questionList.size() * 0.7) {
            message = "Great job! You did well!";
        } else if (score >= questionList.size() * 0.4) {
            message = "Good effort! Keep practicing!";
        } else {
            message = "Keep trying! You can improve!";
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Quiz Completed")
                .setMessage("You got " + score + " out of " + questionList.size() + " correct.\n\n" + message)
                .setCancelable(false)
                .setPositiveButton("Play Again", (dialog, which) -> {
                    score = 0;
                    currentQuestion = 0;
                    Collections.shuffle(questionList);
                    loadQuestion();
                })
                .setNeutralButton("Main Menu", (dialog, which) -> {
                    android.content.Intent intent = new android.content.Intent(QuizActivity.this, MainActivity.class);
                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("View Performance", (dialog, which) -> {
                    startActivity(new android.content.Intent(QuizActivity.this, PerformanceActivity.class));
                    finish();
                })
                .show();
    }


    private void saveQuizResult(int correct, int total) {
        android.content.SharedPreferences prefs = getSharedPreferences("quiz_performance", MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();

        int quizCount = prefs.getInt("quiz_count", 0) + 1;
        float percent = ((float) correct / total) * 100f;

        // Add date record
        String date = new java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(new java.util.Date());

        editor.putFloat("score_" + quizCount, percent);
        editor.putString("date_" + quizCount, date);
        editor.putInt("quiz_count", quizCount);
        editor.apply();

// Leaderboard Logic
        android.content.SharedPreferences lbPrefs = getSharedPreferences("quiz_leaderboard", MODE_PRIVATE);
        android.content.SharedPreferences.Editor lbEditor = lbPrefs.edit();

// Merge duplicates (case-insensitive)
        String key = currentUserName.toLowerCase().trim();
        int currentCount = lbPrefs.getInt(key, 0);

        lbEditor.putInt(key, currentCount + 1);
        lbEditor.apply();
    }



    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
        if (correctSound != null) correctSound.release();
        if (wrongSound != null) wrongSound.release();
    }
}
