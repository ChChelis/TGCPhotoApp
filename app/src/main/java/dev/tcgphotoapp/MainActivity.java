package dev.tcgphotoapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int REQUEST_IMAGE_CAPTURE = 1001;
    private static final String FREE_MODE = "Modo Livre";
    private static final String PREFS = "tcg_photo_app";
    private static final String PREF_PATTERNS = "title_patterns";
    private static final String PREF_REINFORCE = "reinforce_enabled";
    private static final String[] QUALITIES = new String[] {"NM", "SP", "MP", "HP", "D"};

    private final Map<String, CardInfo> cardsByKey = new HashMap<>();
    private final List<String> allEditions = new ArrayList<>();
    private final List<ResultRow> resultRows = new ArrayList<>();
    private final List<TitlePattern> titlePatterns = new ArrayList<>();
    private LinearLayout root;
    private LinearLayout resultsContainer;
    private Spinner defaultEditionSpinner;
    private Spinner defaultQualitySpinner;
    private CheckBox defaultFoilCheck;
    private CheckBox reinforceCheck;
    private ImageView photoPreview;
    private Button rotateButton;
    private ProgressBar progressBar;
    private TextView statusText;
    private Uri photoUri;
    private File photoFile;
    private int manualRotation;
    private List<DetectedTitleFrame> lastDetectedFrames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadTitlePatterns();
        setContentView(buildLoadingLayout());
        loadLocalData();
    }

    private View buildLoadingLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(28), dp(28) + getStatusBarHeight(), dp(28), dp(28));

        ProgressBar loading = new ProgressBar(this);
        loading.setIndeterminate(true);
        layout.addView(loading, centeredWrap());

        TextView title = new TextView(this);
        title.setText("Carregando base local");
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        layout.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Preparando nomes e edições para reconhecimento offline.");
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, 0);
        layout.addView(subtitle, matchWrap());

        return layout;
    }

    private void loadLocalData() {
        new Thread(() -> {
            try {
                loadEditions();
                loadCards();
                runOnUiThread(() -> setContentView(buildMainLayout()));
            } catch (IOException e) {
                runOnUiThread(() -> {
                    TextView error = new TextView(this);
                    error.setText("Falha ao carregar base local: " + e.getMessage());
                    error.setPadding(dp(20), dp(20) + getStatusBarHeight(), dp(20), dp(20));
                    setContentView(error);
                });
            }
        }).start();
    }

    private void loadEditions() throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getAssets().open("editions.tsv")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\t", -1);
                String label = parts.length > 1 && !parts[1].isEmpty()
                        ? parts[0] + " (" + parts[1].toUpperCase(Locale.US) + ")"
                        : parts[0];
                if (!allEditions.contains(label)) {
                    allEditions.add(label);
                }
            }
        }
    }

    private void loadCards() throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getAssets().open("card_names.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\t", -1);
                if (parts.length < 3) {
                    continue;
                }
                List<String> editions = new ArrayList<>();
                for (String edition : parts[2].split("\\|")) {
                    if (!edition.trim().isEmpty()) {
                        editions.add(edition.trim());
                    }
                }
                cardsByKey.put(normalizeKey(parts[0]), new CardInfo(parts[1], editions));
            }
        }
    }

    private View buildMainLayout() {
        ScrollView scrollView = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int side = dp(20);
        int top = dp(20);
        int bottom = dp(24);
        root.setPadding(side, top + getStatusBarHeight(), side, bottom);
        scrollView.setOnApplyWindowInsetsListener((view, insets) -> {
            root.setPadding(side, top + insets.getSystemWindowInsetTop(), side, bottom + insets.getSystemWindowInsetBottom());
            return insets;
        });
        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("TCG Photo App");
        title.setTextSize(24);
        root.addView(title);

        TextView editionLabel = new TextView(this);
        editionLabel.setText("Edição padrão");
        editionLabel.setPadding(0, dp(14), 0, 0);
        root.addView(editionLabel);

        defaultEditionSpinner = new Spinner(this);
        defaultEditionSpinner.setAdapter(new EditionAdapter(allEditions));
        root.addView(defaultEditionSpinner, matchWrap());

        LinearLayout defaultsLine = new LinearLayout(this);
        defaultsLine.setOrientation(LinearLayout.HORIZONTAL);
        defaultsLine.setGravity(Gravity.CENTER_VERTICAL);
        defaultsLine.setPadding(0, dp(8), 0, dp(8));
        root.addView(defaultsLine, matchWrap());

        defaultQualitySpinner = new Spinner(this);
        defaultQualitySpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, QUALITIES));
        defaultsLine.addView(defaultQualitySpinner, weighted(1f));

        defaultFoilCheck = new CheckBox(this);
        defaultFoilCheck.setText("Foil");
        defaultsLine.addView(defaultFoilCheck, fixed(dp(96)));

        reinforceCheck = new CheckBox(this);
        reinforceCheck.setText("Verificar frame e alimentar reforço");
        reinforceCheck.setChecked(getPreferences().getBoolean(PREF_REINFORCE, true));
        reinforceCheck.setOnCheckedChangeListener((buttonView, isChecked) ->
                getPreferences().edit().putBoolean(PREF_REINFORCE, isChecked).apply());
        root.addView(reinforceCheck, matchWrap());

        Button patternsButton = new Button(this);
        patternsButton.setText("Editar padrões de frame");
        patternsButton.setOnClickListener(v -> showPatternsMenu());
        root.addView(patternsButton, matchWrap());

        Button captureButton = new Button(this);
        captureButton.setText("Tirar foto");
        captureButton.setOnClickListener(v -> capturePhoto());
        root.addView(captureButton, matchWrap());

        progressBar = new ProgressBar(this);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, centeredWrap());

        photoPreview = new ImageView(this);
        photoPreview.setAdjustViewBounds(true);
        photoPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photoPreview.setVisibility(View.GONE);
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(320));
        imageParams.setMargins(0, dp(12), 0, dp(12));
        root.addView(photoPreview, imageParams);

        rotateButton = new Button(this);
        rotateButton.setText("Girar foto e reler");
        rotateButton.setVisibility(View.GONE);
        rotateButton.setOnClickListener(v -> {
            manualRotation = (manualRotation + 90) % 360;
            readPhoto();
        });
        root.addView(rotateButton, matchWrap());

        resultsContainer = new LinearLayout(this);
        resultsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(resultsContainer, matchWrap());

        statusText = new TextView(this);
        statusText.setText(cardsByKey.size() + " nomes carregados; " + allEditions.size() + " edições disponíveis.");
        statusText.setTextSize(13);
        statusText.setPadding(0, dp(10), 0, 0);
        root.addView(statusText);

        return scrollView;
    }

    private void capturePhoto() {
        Intent captureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (captureIntent.resolveActivity(getPackageManager()) == null) {
            toast("Nenhum app de câmera encontrado.");
            return;
        }

        try {
            photoFile = createImageFile();
            manualRotation = 0;
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            captureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            captureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(captureIntent, REQUEST_IMAGE_CAPTURE);
        } catch (IOException e) {
            setStatus("Não foi possível preparar a foto: " + e.getMessage());
        } catch (ActivityNotFoundException e) {
            toast("Nenhum app de câmera conseguiu abrir.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMAGE_CAPTURE) {
            return;
        }
        if (resultCode == RESULT_OK && photoUri != null) {
            readPhoto();
        } else {
            setStatus("Captura cancelada.");
        }
    }

    private void readPhoto() {
        setBusy(true);
        setStatus("Lendo foto...");
        try {
            if (manualRotation == 0) {
                photoPreview.setImageURI(photoUri);
            } else {
                photoPreview.setImageBitmap(loadRotatedBitmap(manualRotation));
            }
            photoPreview.setVisibility(View.VISIBLE);
            rotateButton.setVisibility(View.VISIBLE);
            InputImage image = manualRotation == 0
                    ? InputImage.fromFilePath(this, photoUri)
                    : InputImage.fromBitmap(loadRotatedBitmap(manualRotation), 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(result -> {
                        ScanResult scanResult = findCards(result, image.getWidth(), image.getHeight());
                        showResults(scanResult.cards);
                        lastDetectedFrames = scanResult.frames;
                        if (reinforceCheck != null && reinforceCheck.isChecked()) {
                            showFrameReview(scanResult.frames);
                        }
                    })
                    .addOnFailureListener(e -> setStatus("Falha no OCR: " + e.getMessage()))
                    .addOnCompleteListener(task -> setBusy(false));
        } catch (IOException e) {
            setBusy(false);
            setStatus("Não foi possível ler a foto: " + e.getMessage());
        }
    }

    private ScanResult findCards(Text result, int imageWidth, int imageHeight) {
        Map<String, CardScan> grouped = new LinkedHashMap<>();
        List<DetectedTitleFrame> frames = new ArrayList<>();
        int width = Math.max(1, imageWidth);
        int height = Math.max(1, imageHeight);
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                Rect box = line.getBoundingBox();
                if (box == null) {
                    continue;
                }
                CardInfo info = cardsByKey.get(normalizeKey(line.getText()));
                if (info == null) {
                    continue;
                }
                DetectedTitleFrame frame = detectTitleFrame(box, width, height);
                if (frame == null) {
                    continue;
                }
                frames.add(frame);
                String key = normalizeKey(info.name);
                CardScan scan = grouped.get(key);
                if (scan == null) {
                    grouped.put(key, new CardScan(info.name, info.editions, 1));
                } else {
                    scan.quantity++;
                }
            }
        }
        return new ScanResult(new ArrayList<>(grouped.values()), frames);
    }

    private DetectedTitleFrame detectTitleFrame(Rect box, int imageWidth, int imageHeight) {
        RectF normalized = normalizeRect(box, imageWidth, imageHeight);
        float centerX = (normalized.left + normalized.right) / 2f;
        float centerY = (normalized.top + normalized.bottom) / 2f;
        for (TitlePattern pattern : titlePatterns) {
            if (pattern.contains(centerX, centerY)) {
                return new DetectedTitleFrame(pattern, normalized, false);
            }
        }
        for (TitlePattern pattern : titlePatterns) {
            if (pattern.isSimilarTitleLine(normalized)) {
                return new DetectedTitleFrame(pattern, normalized, true);
            }
        }
        return null;
    }

    private RectF normalizeRect(Rect rect, int imageWidth, int imageHeight) {
        return new RectF(
                clamp(rect.left / (float) imageWidth),
                clamp(rect.top / (float) imageHeight),
                clamp(rect.right / (float) imageWidth),
                clamp(rect.bottom / (float) imageHeight)
        );
    }

    private float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private SharedPreferences getPreferences() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void loadTitlePatterns() {
        titlePatterns.clear();
        String saved = getPreferences().getString(PREF_PATTERNS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String row : saved.split("\n")) {
                TitlePattern pattern = TitlePattern.fromStorage(row);
                if (pattern != null) {
                    titlePatterns.add(pattern);
                }
            }
        }
        if (titlePatterns.isEmpty()) {
            titlePatterns.add(new TitlePattern("Frame padrão", 0.07f, 0.055f, 0.93f, 0.18f, 0, 0, "Criado como padrão inicial."));
            saveTitlePatterns();
        }
    }

    private void saveTitlePatterns() {
        StringBuilder builder = new StringBuilder();
        for (TitlePattern pattern : titlePatterns) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(pattern.toStorage());
        }
        getPreferences().edit().putString(PREF_PATTERNS, builder.toString()).apply();
    }

    private String confidenceLabel(TitlePattern pattern) {
        return pattern.confidence() + "% (" + pattern.positives + "+/" + pattern.negatives + "-)";
    }

    private void showFrameReview(List<DetectedTitleFrame> frames) {
        if (photoFile == null || frames.isEmpty()) {
            return;
        }
        try {
            Bitmap bitmap = loadRotatedBitmap(manualRotation);
            FramePreviewView preview = new FramePreviewView(this, bitmap, frames);
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(dp(12), dp(12), dp(12), dp(8));

            TextView title = new TextView(this);
            title.setText("Confira os frames de título");
            title.setTextSize(18);
            layout.addView(title, matchWrap());

            TextView info = new TextView(this);
            info.setText("Verde: frame fixo. Azul: região similar detectada.");
            info.setTextSize(13);
            layout.addView(info, matchWrap());

            layout.addView(preview, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360)));

            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setView(layout)
                    .setPositiveButton("Confirmar", (d, which) -> confirmFrames(frames))
                    .setNegativeButton("Corrigir", null)
                    .setNeutralButton("Padrões", null)
                    .create();
            dialog.setOnShowListener(d -> {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                    dialog.dismiss();
                    showFrameEditor(null);
                });
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> showPatternsMenu());
            });
            dialog.show();
        } catch (IOException e) {
            setStatus("Não foi possível revisar frame: " + e.getMessage());
        }
    }

    private void confirmFrames(List<DetectedTitleFrame> frames) {
        Map<TitlePattern, Integer> hits = new HashMap<>();
        for (DetectedTitleFrame frame : frames) {
            hits.put(frame.pattern, hits.getOrDefault(frame.pattern, 0) + 1);
        }
        for (Map.Entry<TitlePattern, Integer> entry : hits.entrySet()) {
            TitlePattern pattern = entry.getKey();
            pattern.positives += entry.getValue();
            pattern.addLog("+" + entry.getValue() + " confirmação(ões)");
        }
        saveTitlePatterns();
        setStatus("Frames confirmados. Confiança atualizada.");
    }

    private void showFrameEditor(@Nullable TitlePattern source) {
        if (photoFile == null) {
            toast("Tire uma foto antes de ajustar um frame.");
            return;
        }
        try {
            Bitmap bitmap = loadRotatedBitmap(manualRotation);
            TitlePattern base = source == null ? titlePatterns.get(0) : source;
            EditableFrameView editor = new EditableFrameView(this, bitmap, new RectF(base.left, base.top, base.right, base.bottom));
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(dp(12), dp(12), dp(12), dp(8));

            EditText nameInput = new EditText(this);
            nameInput.setSingleLine(true);
            nameInput.setHint("Nome do padrão");
            nameInput.setText(source == null ? nextPatternName() : source.name);
            layout.addView(nameInput, matchWrap());

            TextView help = new TextView(this);
            help.setText("Arraste a caixa ou os cantos para cobrir só o título.");
            help.setTextSize(13);
            layout.addView(help, matchWrap());

            layout.addView(editor, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(380)));

            new AlertDialog.Builder(this)
                    .setTitle(source == null ? "Novo frame" : "Editar frame")
                    .setView(layout)
                    .setPositiveButton("Salvar", (dialog, which) -> saveEditedFrame(source, nameInput.getText().toString(), editor.getNormalizedRect()))
                    .setNegativeButton("Cancelar", null)
                    .show();
        } catch (IOException e) {
            setStatus("Não foi possível editar frame: " + e.getMessage());
        }
    }

    private String nextPatternName() {
        return "Frame " + (titlePatterns.size() + 1);
    }

    private void saveEditedFrame(@Nullable TitlePattern source, String name, RectF rect) {
        String cleanName = name == null || name.trim().isEmpty() ? nextPatternName() : name.trim();
        if (source == null) {
            TitlePattern pattern = new TitlePattern(cleanName, rect.left, rect.top, rect.right, rect.bottom, 0, 1, "Criado por correção manual.");
            titlePatterns.add(pattern);
        } else {
            source.name = cleanName;
            source.left = rect.left;
            source.top = rect.top;
            source.right = rect.right;
            source.bottom = rect.bottom;
            source.negatives++;
            source.addLog("Correção manual do frame.");
        }
        saveTitlePatterns();
        setStatus("Padrão de frame salvo.");
    }

    private void showPatternsMenu() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(12), dp(8), dp(12), dp(8));
        for (TitlePattern pattern : titlePatterns) {
            TextView item = menuItem(pattern.name + " - confiança " + confidenceLabel(pattern));
            item.setOnClickListener(v -> showPatternDetails(pattern));
            layout.addView(item, matchWrap());
        }
        Button add = new Button(this);
        add.setText("Novo padrão pela foto atual");
        add.setOnClickListener(v -> showFrameEditor(null));
        layout.addView(add, matchWrap());

        new AlertDialog.Builder(this)
                .setTitle("Padrões de frame")
                .setView(layout)
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void showPatternDetails(TitlePattern pattern) {
        StringBuilder message = new StringBuilder();
        message.append("Confiança: ").append(confidenceLabel(pattern)).append("\n\n");
        message.append("Área: ")
                .append(String.format(Locale.US, "%.2f, %.2f, %.2f, %.2f", pattern.left, pattern.top, pattern.right, pattern.bottom))
                .append("\n\nLog:\n")
                .append(pattern.log.replace(";", "\n"));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(pattern.name)
                .setMessage(message.toString())
                .setPositiveButton("Editar", null)
                .setNegativeButton("Fechar", null)
                .setNeutralButton(titlePatterns.size() > 1 ? "Excluir" : "Padrão base", null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                dialog.dismiss();
                showFrameEditor(pattern);
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                if (titlePatterns.size() <= 1) {
                    toast("Mantenha ao menos um padrão.");
                    return;
                }
                titlePatterns.remove(pattern);
                saveTitlePatterns();
                dialog.dismiss();
                setStatus("Padrão excluído.");
            });
        });
        dialog.show();
    }

    private void showResults(List<CardScan> cards) {
        resultRows.clear();
        resultsContainer.removeAllViews();
        String selectedEdition = currentDefaultEdition();
        for (CardScan card : cards) {
            List<String> editionOptions = editionOptionsFor(card, selectedEdition);
            ResultRow row = buildResultRow(card.name, card.quantity, editionOptions);
            resultRows.add(row);
            resultsContainer.addView(row.container, matchWrap());
        }
        setStatus(cards.isEmpty() ? "Nenhum nome de carta reconhecido." : cards.size() + " carta(s) reconhecida(s).");
    }

    private List<String> editionOptionsFor(CardScan card, String selectedEdition) {
        List<String> options = new ArrayList<>();
        if (!selectedEdition.equals(FREE_MODE) && card.editions.contains(selectedEdition)) {
            options.add(selectedEdition);
        } else {
            options.add("");
        }
        for (String edition : card.editions) {
            if (!options.contains(edition)) {
                options.add(edition);
            }
        }
        return options;
    }

    private void duplicateRow(ResultRow source) {
        CardScan card = new CardScan(source.nameInput.getText().toString(), spinnerValues(source.editionSpinner), 1);
        int index = resultsContainer.indexOfChild(source.container);
        showInsertedRow(card, index + 1);
    }

    private void showInsertedRow(CardScan card, int index) {
        ResultRow row = buildResultRow(card.name, card.quantity, card.editions);
        resultRows.add(row);
        resultsContainer.addView(row.container, Math.max(0, Math.min(index, resultsContainer.getChildCount())), matchWrap());
    }

    private ResultRow buildResultRow(String name, int quantity, List<String> editionOptions) {
        ResultRow row = new ResultRow();
        row.container = new LinearLayout(this);
        row.container.setOrientation(LinearLayout.VERTICAL);
        row.container.setPadding(0, dp(10), 0, dp(10));

        row.nameInput = new EditText(this);
        row.nameInput.setSingleLine(true);
        row.nameInput.setText(name);
        row.nameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        row.container.addView(row.nameInput, matchWrap());

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        row.container.addView(line, matchWrap());

        row.editionSpinner = new Spinner(this);
        row.editionSpinner.setAdapter(new EditionAdapter(editionOptions));
        line.addView(row.editionSpinner, weighted(3f));

        row.quantityInput = new EditText(this);
        row.quantityInput.setSingleLine(true);
        row.quantityInput.setText(String.valueOf(quantity));
        row.quantityInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        line.addView(row.quantityInput, fixed(dp(42)));

        row.qualitySpinner = new Spinner(this);
        row.qualitySpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, QUALITIES));
        row.qualitySpinner.setSelection(defaultQualitySpinner == null ? 0 : defaultQualitySpinner.getSelectedItemPosition());
        line.addView(row.qualitySpinner, fixed(dp(86)));

        row.foilCheck = new CheckBox(this);
        row.foilCheck.setText("Foil");
        row.foilCheck.setChecked(defaultFoilCheck != null && defaultFoilCheck.isChecked());
        line.addView(row.foilCheck, fixed(dp(86)));

        Button menuButton = new Button(this);
        menuButton.setText("⋮");
        menuButton.setOnClickListener(v -> toast("Segure para ajustar quantidade."));
        menuButton.setOnLongClickListener(v -> {
            showQuantityMenu(row, menuButton);
            return true;
        });
        line.addView(menuButton, fixed(dp(48)));

        View separator = new View(this);
        separator.setBackgroundColor(Color.LTGRAY);
        LinearLayout.LayoutParams separatorParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        separatorParams.setMargins(0, dp(8), 0, 0);
        row.container.addView(separator, separatorParams);
        return row;
    }

    private void showQuantityMenu(ResultRow row, View anchor) {
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackgroundColor(Color.WHITE);
        int padding = dp(12);
        menu.setPadding(padding, padding, padding, padding);
        final PopupWindow[] popupHolder = new PopupWindow[1];

        TextView add = menuItem("Adicionar quantidade");
        add.setOnClickListener(v -> {
            int current = parseQuantity(row.quantityInput.getText().toString());
            if (current > 1) {
                row.quantityInput.setText(String.valueOf(current - 1));
            }
            duplicateRow(row);
            if (popupHolder[0] != null) {
                popupHolder[0].dismiss();
            }
        });
        menu.addView(add, matchWrap());

        TextView remove = menuItem("Remover quantidade");
        remove.setOnClickListener(v -> {
            int current = parseQuantity(row.quantityInput.getText().toString());
            if (current > 1) {
                row.quantityInput.setText(String.valueOf(current - 1));
            } else {
                resultsContainer.removeView(row.container);
                resultRows.remove(row);
            }
            if (popupHolder[0] != null) {
                popupHolder[0].dismiss();
            }
        });
        menu.addView(remove, matchWrap());

        PopupWindow popup = new PopupWindow(menu, dp(220), LinearLayout.LayoutParams.WRAP_CONTENT, true);
        popupHolder[0] = popup;
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.WHITE));
        popup.showAsDropDown(anchor);
    }

    private TextView menuItem(String text) {
        TextView item = new TextView(this);
        item.setText(text);
        item.setTextSize(16);
        item.setPadding(dp(8), dp(10), dp(8), dp(10));
        return item;
    }

    private int parseQuantity(String value) {
        try {
            return Math.max(1, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private List<String> spinnerValues(Spinner spinner) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < spinner.getAdapter().getCount(); index++) {
            values.add(String.valueOf(spinner.getAdapter().getItem(index)));
        }
        return values;
    }

    private String currentDefaultEdition() {
        Object selected = defaultEditionSpinner.getSelectedItem();
        return selected == null ? FREE_MODE : selected.toString();
    }

    private File createImageFile() throws IOException {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File storageDir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "captures");
        if (!storageDir.exists() && !storageDir.mkdirs()) {
            throw new IOException("pasta de fotos indisponível");
        }
        return File.createTempFile("tcg_" + timestamp + "_", ".jpg", storageDir);
    }

    private Bitmap loadRotatedBitmap(int rotation) throws IOException {
        Bitmap bitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
        if (bitmap == null) {
            throw new IOException("imagem capturada inválida");
        }
        if (rotation == 0) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private String normalizeKey(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z0-9]+", "")
                .toLowerCase(Locale.US);
    }

    private void setBusy(boolean busy) {
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void setStatus(String message) {
        statusText.setText(message);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams centeredWrap() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dp(12), 0, dp(12));
        return params;
    }

    private LinearLayout.LayoutParams weighted(float weight) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private LinearLayout.LayoutParams fixed(int width) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private String editionCode(String label) {
        if (label == null || label.isEmpty() || label.equals(FREE_MODE)) {
            return label == null ? "" : label;
        }
        int open = label.lastIndexOf('(');
        int close = label.lastIndexOf(')');
        if (open >= 0 && close > open) {
            String code = label.substring(open + 1, close).trim();
            return code.length() > 6 ? code.substring(0, 6) + "..." : code;
        }
        return label.length() > 6 ? label.substring(0, 6) + "..." : label;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private int getStatusBarHeight() {
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return resourceId > 0 ? getResources().getDimensionPixelSize(resourceId) : 0;
    }

    private class FramePreviewView extends View {
        private final Bitmap bitmap;
        private final List<DetectedTitleFrame> frames;
        private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FramePreviewView(Activity context, Bitmap bitmap, List<DetectedTitleFrame> frames) {
            super(context);
            this.bitmap = bitmap;
            this.frames = frames;
            framePaint.setStyle(Paint.Style.STROKE);
            framePaint.setStrokeWidth(dp(3));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            DrawBounds bounds = drawBitmap(canvas, bitmap, imagePaint, this);
            for (DetectedTitleFrame frame : frames) {
                framePaint.setColor(frame.inferred ? Color.rgb(20, 120, 220) : Color.rgb(0, 150, 70));
                canvas.drawRect(toViewRect(frame.rect, bounds), framePaint);
            }
        }
    }

    private class EditableFrameView extends View {
        private static final int NONE = 0;
        private static final int MOVE = 1;
        private static final int TOP_LEFT = 2;
        private static final int TOP_RIGHT = 3;
        private static final int BOTTOM_LEFT = 4;
        private static final int BOTTOM_RIGHT = 5;

        private final Bitmap bitmap;
        private final RectF rect;
        private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private DrawBounds lastBounds;
        private int mode = NONE;
        private float lastX;
        private float lastY;

        EditableFrameView(Activity context, Bitmap bitmap, RectF rect) {
            super(context);
            this.bitmap = bitmap;
            this.rect = rect;
            framePaint.setStyle(Paint.Style.STROKE);
            framePaint.setStrokeWidth(dp(3));
            framePaint.setColor(Color.rgb(220, 60, 20));
        }

        RectF getNormalizedRect() {
            normalizeEditableRect();
            return new RectF(rect);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            lastBounds = drawBitmap(canvas, bitmap, imagePaint, this);
            RectF viewRect = toViewRect(rect, lastBounds);
            canvas.drawRect(viewRect, framePaint);
            Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            handlePaint.setColor(Color.rgb(220, 60, 20));
            float radius = dp(7);
            canvas.drawCircle(viewRect.left, viewRect.top, radius, handlePaint);
            canvas.drawCircle(viewRect.right, viewRect.top, radius, handlePaint);
            canvas.drawCircle(viewRect.left, viewRect.bottom, radius, handlePaint);
            canvas.drawCircle(viewRect.right, viewRect.bottom, radius, handlePaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (lastBounds == null) {
                return true;
            }
            float x = event.getX();
            float y = event.getY();
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                mode = hitMode(x, y);
                lastX = x;
                lastY = y;
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = (x - lastX) / lastBounds.width();
                float dy = (y - lastY) / lastBounds.height();
                applyDrag(dx, dy);
                lastX = x;
                lastY = y;
                invalidate();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                mode = NONE;
                return true;
            }
            return true;
        }

        private int hitMode(float x, float y) {
            RectF viewRect = toViewRect(rect, lastBounds);
            float hit = dp(28);
            if (distance(x, y, viewRect.left, viewRect.top) <= hit) return TOP_LEFT;
            if (distance(x, y, viewRect.right, viewRect.top) <= hit) return TOP_RIGHT;
            if (distance(x, y, viewRect.left, viewRect.bottom) <= hit) return BOTTOM_LEFT;
            if (distance(x, y, viewRect.right, viewRect.bottom) <= hit) return BOTTOM_RIGHT;
            return viewRect.contains(x, y) ? MOVE : NONE;
        }

        private void applyDrag(float dx, float dy) {
            if (mode == MOVE) {
                rect.offset(dx, dy);
            } else if (mode == TOP_LEFT) {
                rect.left += dx;
                rect.top += dy;
            } else if (mode == TOP_RIGHT) {
                rect.right += dx;
                rect.top += dy;
            } else if (mode == BOTTOM_LEFT) {
                rect.left += dx;
                rect.bottom += dy;
            } else if (mode == BOTTOM_RIGHT) {
                rect.right += dx;
                rect.bottom += dy;
            }
            normalizeEditableRect();
        }

        private void normalizeEditableRect() {
            if (rect.left > rect.right) {
                float tmp = rect.left;
                rect.left = rect.right;
                rect.right = tmp;
            }
            if (rect.top > rect.bottom) {
                float tmp = rect.top;
                rect.top = rect.bottom;
                rect.bottom = tmp;
            }
            float width = Math.max(0.04f, rect.width());
            float height = Math.max(0.02f, rect.height());
            rect.left = clamp(rect.left);
            rect.top = clamp(rect.top);
            rect.right = clamp(rect.left + width);
            rect.bottom = clamp(rect.top + height);
        }

        private float distance(float x1, float y1, float x2, float y2) {
            float dx = x1 - x2;
            float dy = y1 - y2;
            return (float) Math.sqrt(dx * dx + dy * dy);
        }
    }

    private DrawBounds drawBitmap(Canvas canvas, Bitmap bitmap, Paint paint, View view) {
        float viewWidth = Math.max(1, view.getWidth());
        float viewHeight = Math.max(1, view.getHeight());
        float scale = Math.min(viewWidth / bitmap.getWidth(), viewHeight / bitmap.getHeight());
        float width = bitmap.getWidth() * scale;
        float height = bitmap.getHeight() * scale;
        float left = (viewWidth - width) / 2f;
        float top = (viewHeight - height) / 2f;
        RectF dest = new RectF(left, top, left + width, top + height);
        canvas.drawColor(Color.rgb(245, 245, 245));
        canvas.drawBitmap(bitmap, null, dest, paint);
        return new DrawBounds(left, top, width, height);
    }

    private RectF toViewRect(RectF normalized, DrawBounds bounds) {
        return new RectF(
                bounds.left + normalized.left * bounds.width,
                bounds.top + normalized.top * bounds.height,
                bounds.left + normalized.right * bounds.width,
                bounds.top + normalized.bottom * bounds.height
        );
    }

    private static class DrawBounds {
        final float left;
        final float top;
        final float width;
        final float height;

        DrawBounds(float left, float top, float width, float height) {
            this.left = left;
            this.top = top;
            this.width = width;
            this.height = height;
        }

        float width() {
            return width;
        }

        float height() {
            return height;
        }
    }

    private static class ScanResult {
        final List<CardScan> cards;
        final List<DetectedTitleFrame> frames;

        ScanResult(List<CardScan> cards, List<DetectedTitleFrame> frames) {
            this.cards = cards;
            this.frames = frames;
        }
    }

    private static class DetectedTitleFrame {
        final TitlePattern pattern;
        final RectF rect;
        final boolean inferred;

        DetectedTitleFrame(TitlePattern pattern, RectF rect, boolean inferred) {
            this.pattern = pattern;
            this.rect = rect;
            this.inferred = inferred;
        }
    }

    private static class TitlePattern {
        String name;
        float left;
        float top;
        float right;
        float bottom;
        int positives;
        int negatives;
        String log;

        TitlePattern(String name, float left, float top, float right, float bottom, int positives, int negatives, String log) {
            this.name = name;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.positives = positives;
            this.negatives = negatives;
            this.log = log == null || log.isEmpty() ? "Criado." : log;
        }

        boolean contains(float x, float y) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }

        boolean isSimilarTitleLine(RectF rect) {
            float patternWidth = Math.max(0.01f, right - left);
            float patternHeight = Math.max(0.01f, bottom - top);
            float lineWidth = Math.max(0.01f, rect.width());
            float lineHeight = Math.max(0.01f, rect.height());
            float patternRatio = patternWidth / patternHeight;
            float lineRatio = lineWidth / lineHeight;
            boolean similarHeight = lineHeight >= patternHeight * 0.20f && lineHeight <= patternHeight * 0.95f;
            boolean similarRatio = lineRatio >= patternRatio * 0.18f && lineRatio <= patternRatio * 1.25f;
            boolean readableBand = rect.top >= 0.02f && rect.bottom <= 0.96f;
            return similarHeight && similarRatio && readableBand;
        }

        int confidence() {
            int value = (positives * 5) - (negatives * 8);
            return Math.max(0, Math.min(100, value));
        }

        void addLog(String entry) {
            String stamped = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()) + " - " + entry;
            log = log == null || log.isEmpty() ? stamped : log + ";" + stamped;
        }

        String toStorage() {
            return safe(name) + "\t" + left + "\t" + top + "\t" + right + "\t" + bottom + "\t" + positives + "\t" + negatives + "\t" + safe(log);
        }

        static TitlePattern fromStorage(String row) {
            String[] parts = row.split("\\t", -1);
            if (parts.length < 8) {
                return null;
            }
            try {
                return new TitlePattern(
                        parts[0],
                        Float.parseFloat(parts[1]),
                        Float.parseFloat(parts[2]),
                        Float.parseFloat(parts[3]),
                        Float.parseFloat(parts[4]),
                        Integer.parseInt(parts[5]),
                        Integer.parseInt(parts[6]),
                        parts[7]
                );
            } catch (NumberFormatException e) {
                return null;
            }
        }

        private static String safe(String value) {
            return value == null ? "" : value.replace("\t", " ").replace("\n", " ").replace("\r", " ");
        }
    }

    private static class CardInfo {
        final String name;
        final List<String> editions;

        CardInfo(String name, List<String> editions) {
            this.name = name;
            this.editions = editions;
        }
    }

    private static class CardScan {
        final String name;
        final List<String> editions;
        int quantity;

        CardScan(String name, List<String> editions, int quantity) {
            this.name = name;
            this.editions = editions;
            this.quantity = quantity;
        }
    }

    private static class ResultRow {
        LinearLayout container;
        EditText nameInput;
        EditText quantityInput;
        Spinner qualitySpinner;
        CheckBox foilCheck;
        Spinner editionSpinner;
    }

    private class EditionAdapter extends ArrayAdapter<String> {
        EditionAdapter(List<String> values) {
            super(MainActivity.this, android.R.layout.simple_spinner_dropdown_item, values);
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        }

        @Override
        public View getView(int position, View convertView, android.view.ViewGroup parent) {
            TextView view = (TextView) super.getView(position, convertView, parent);
            view.setText(editionCode(getItem(position)));
            view.setSingleLine(true);
            view.setGravity(Gravity.CENTER_VERTICAL);
            return view;
        }

        @Override
        public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
            TextView view = (TextView) super.getDropDownView(position, convertView, parent);
            view.setText(getItem(position));
            return view;
        }
    }
}
