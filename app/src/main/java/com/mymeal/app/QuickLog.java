package com.mymeal.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;
import android.widget.Toast;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

final class QuickLog {
    private static final Pattern FOOD = Pattern.compile("^(.+?)\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(g|그램|ml)?$", Pattern.CASE_INSENSITIVE);
    private final MainActivity app;

    QuickLog(MainActivity app) {
        this.app = app;
    }

    void open() {
        EditText input = new EditText(app);
        input.setHint("점심 닭안심 150g, 잡곡밥 200g");
        AlertDialog dialog = new AlertDialog.Builder(app)
                .setTitle("한 줄로 기록 · " + app.day)
                .setMessage("끼니와 음식, 분량을 입력하세요. 음식 사전과 그날의 식단에서 찾습니다.")
                .setView(input).setNegativeButton("취소", null).setPositiveButton("확인", null).create();
        dialog.setOnShowListener(event -> dialog.getButton(-1).setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            for (int meal = 0; meal < MealPlan.meals.length; meal++) {
                String name = MealPlan.meals[meal];
                if (text.startsWith(name)) {
                    String foods = text.substring(name.length()).replaceFirst("^(으로|에)?[\\s:：]*", "")
                            .replaceFirst("\\s*(먹었어요|먹었다|먹었어)[.!]?$", "").trim();
                    preview(dialog, input, meal, foods);
                    return;
                }
            }
            input.setError("아침, 점심, 간식, 저녁 중 하나로 시작해 주세요.");
        }));
        dialog.show();
    }

    private void preview(AlertDialog entry, EditText input, int meal, String text) {
        Map<String,String[]> lookup = new LinkedHashMap<>();
        for (String item : app.catalog()) addFood(lookup, item);
        for (String item : app.activePlan(meal)) addFood(lookup, item);
        JSONArray batch = new JSONArray();
        StringBuilder lines = new StringBuilder();
        for (String part : text.split("[,，\\n]", -1)) {
            Matcher match = FOOD.matcher(part.trim());
            if (!match.matches()) {
                input.setError("음식마다 분량을 적고 쉼표로 구분해 주세요.");
                return;
            }
            String name = match.group(1).trim();
            String[] info = lookup.get(name.replace(" ", ""));
            if (info == null) {
                input.setError("‘" + name + "’의 영양정보를 찾지 못했어요. 이름을 확인하거나 음식 기록에서 직접 입력해 주세요.");
                return;
            }
            if ("ml".equalsIgnoreCase(match.group(3)) && !info[0].equals("우유")) {
                input.setError("우유 외의 음식은 g으로 입력해 주세요.");
                return;
            }
            double grams = Double.parseDouble(match.group(2));
            if (grams <= 0 || grams > 10000) {
                input.setError("분량은 0g보다 크고 10,000g 이하여야 합니다.");
                return;
            }
            double scale = grams / 100;
            JSONObject food = app.food(info[0], grams, Double.parseDouble(info[2])*scale,
                    Double.parseDouble(info[3])*scale, Double.parseDouble(info[4])*scale,
                    Double.parseDouble(info[5])*scale);
            batch.put(food);
            lines.append(info[0]).append("  ").append(match.group(2)).append("g · ")
                    .append(Math.round(food.optDouble("k"))).append(" kcal\n");
        }
        new AlertDialog.Builder(app).setTitle(app.day + " · " + MealPlan.meals[meal])
                .setMessage(lines.toString().trim()).setNegativeButton("수정", null)
                .setPositiveButton("기록 저장", (d,w) -> {
                    JSONArray rows = app.rows(meal);
                    for (int i=0; i<batch.length(); i++) rows.put(batch.optJSONObject(i));
                    entry.dismiss();
                    app.save(meal, rows);
                    Toast.makeText(app,"식단을 기록했어요.",Toast.LENGTH_SHORT).show();
                }).show();
    }

    private void addFood(Map<String,String[]> lookup, String item) {
        String[] fields = item.split("\\|");
        lookup.put(fields[0].replace(" ", ""), fields);
    }

    void ask() {
        StringBuilder prompt = new StringBuilder(app.day + " 식단 기록입니다.\n");
        double[] total = new double[4];
        int count = 0;
        for (int meal = 0; meal < MealPlan.meals.length; meal++) {
            JSONArray rows = app.rows(meal);
            if (rows.length() == 0) continue;
            prompt.append("\n").append(MealPlan.meals[meal]).append(" · ");
            for (int i=0; i<rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row == null) continue;
                if (i > 0) prompt.append(", ");
                prompt.append(row.optString("name")).append(" ").append(app.fmt(row.optDouble("g"))).append("g");
                count++;
            }
            double[] sums = app.sums(meal);
            for (int i=0; i<4; i++) total[i] += sums[i];
        }
        if (count == 0) {
            Toast.makeText(app,"선택한 날짜에 식단을 먼저 기록해 주세요.",Toast.LENGTH_LONG).show();
            return;
        }
        prompt.append("\n\n추정 섭취량 · ").append(app.nutrition(total))
                .append("\n식단을 간단히 요약하고 다음 끼니에 보완할 점 한 가지를 알려줘.");
        EditText message = new EditText(app);
        message.setMaxLines(8);
        message.setText(prompt);
        new AlertDialog.Builder(app).setTitle("ChatGPT에 물어볼 내용")
                .setMessage("내용을 복사한 뒤 ChatGPT 대화창에 붙여넣어 보내세요.")
                .setView(message).setNegativeButton("취소", null)
                .setPositiveButton("복사하고 ChatGPT 열기", (d,w) -> {
                    String text = message.getText().toString().trim();
                    if (text.isEmpty()) return;
                    ClipboardManager clipboard = (ClipboardManager) app.getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("식단 질문",text));
                    try {
                        app.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/")));
                    } catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(app,"복사했어요. ChatGPT에서 붙여넣어 주세요.",Toast.LENGTH_LONG).show();
                    }
                }).show();
    }
}
