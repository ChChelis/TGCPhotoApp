package dev.tcgphotoapp;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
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
    private static final String[] QUALITIES = new String[] {"NM", "SP", "MP", "HP", "D"};

    private final Map<String, CardInfo> cardsByKey = new HashMap<>();
    private final List<String> allEditions = new ArrayList<>();
    private final List<ResultRow> resultRows = new ArrayList<>();
    private LinearLayout root;
    private LinearLayout resultsContainer;
    private Spinner defaultEditionSpinner;
    private Spinner defaultQualitySpinner;
    private CheckBox defaultFoilCheck;
    private ImageView photoPreview;
    private Button rotateButton;
    private ProgressBar progressBar;
    private TextView statusText;
    private Uri photoUri;
    private File photoFile;
    private int manualRotation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
                    .addOnSuccessListener(result -> showResults(findCards(result)))
                    .addOnFailureListener(e -> setStatus("Falha no OCR: " + e.getMessage()))
                    .addOnCompleteListener(task -> setBusy(false));
        } catch (IOException e) {
            setBusy(false);
            setStatus("Não foi possível ler a foto: " + e.getMessage());
        }
    }

    private List<CardScan> findCards(Text result) {
        Map<String, CardScan> grouped = new LinkedHashMap<>();
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                CardInfo info = cardsByKey.get(normalizeKey(line.getText()));
                if (info == null) {
                    continue;
                }
                String key = normalizeKey(info.name);
                CardScan scan = grouped.get(key);
                if (scan == null) {
                    grouped.put(key, new CardScan(info.name, info.editions, 1));
                } else {
                    scan.quantity++;
                }
            }
        }
        return new ArrayList<>(grouped.values());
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
