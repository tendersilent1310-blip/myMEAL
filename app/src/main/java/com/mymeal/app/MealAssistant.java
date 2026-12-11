package com.mymeal.app;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MealAssistant {
    private static final Pattern MEAL = Pattern.compile("^(아침|점심|간식|저녁)(?:으로|에|은|는)?\\s*");
    private static final Pattern ENERGY = Pattern.compile("칼로리|열량|영양|단백질|지방|탄수화물|kcal",Pattern.CASE_INSENSITIVE);
    private static final String HELP = "예를 들어 ‘점심 닭안심 150g 먹었어’, ‘우유 200ml 칼로리’, ‘오늘 단백질 얼마나 남았어?’, ‘어제 기록 보여줘’라고 입력해 보세요.";
    private final MainActivity app;
    private EditText input;
    private TextView response;
    private String draft;
    private String answer;
    private final java.util.ArrayList<String> conversation;
    private FrameLayout home;
    private LinearLayout thread;
    private ScrollView transcript;


    MealAssistant(MainActivity app, Bundle state) {
        this.app=app;
        java.util.ArrayList<String> restored=state==null?null:state.getStringArrayList("conversation");
        conversation=restored==null?new java.util.ArrayList<>():restored;
        draft=state==null?"":state.getString("assistantDraft","");
        answer=state==null?"":state.getString("assistantAnswer","");
    }

    void saveState(Bundle state) {
        state.putStringArrayList("conversation",new java.util.ArrayList<>(conversation));
        state.putString("assistantDraft",input.getText().toString());
        state.putString("assistantAnswer",answer);
    }

    View home() {
        home=new FrameLayout(app);
        thread=null;
        if(conversation.isEmpty())home.addView(app.live.home());
        else showThread();
        return home;
    }

    private void showThread() {
        home.removeAllViews();
        transcript=new ScrollView(app);
        thread=new LinearLayout(app);
        thread.setOrientation(LinearLayout.VERTICAL);
        thread.setPadding(app.dp(16),app.dp(16),app.dp(16),app.dp(12));
        transcript.addView(thread);
        home.addView(transcript);
        for(String message:conversation)addBubble(message);
        transcript.post(()->transcript.fullScroll(View.FOCUS_DOWN));
    }

    private void addBubble(String entry) {
        boolean mine=entry.charAt(0)=='U';
        TextView bubble=new TextView(app);
        bubble.setText(entry.substring(1));
        bubble.setTextColor(app.ink());
        bubble.setTextSize(16);
        bubble.setTextIsSelectable(true);
        bubble.setPadding(app.dp(14),app.dp(10),app.dp(14),app.dp(10));
        bubble.setBackground(app.rounded(mine?(app.dark()?0xff263e32:0xffdeeddf):app.surface(),18));
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-2,-2);
        layout.gravity=mine?android.view.Gravity.END:android.view.Gravity.START;
        layout.setMargins(mine?app.dp(36):0,app.dp(5),mine?0:app.dp(36),app.dp(5));
        thread.addView(bubble,layout);
    }

    private void remember(boolean mine,String text) {
        String entry=(mine?"U":"A")+text;
        conversation.add(entry);
        if(conversation.size()>40)conversation.remove(0);
        if(app.tab!=4 || home==null)return;
        if(thread==null){showThread();return;}
        if(thread.getChildCount()==40)thread.removeViewAt(0);
        addBubble(entry);
        transcript.post(()->transcript.fullScroll(View.FOCUS_DOWN));
    }

    void attach(LinearLayout shell) {
        if(input!=null) draft=input.getText().toString();
        shell.setFocusableInTouchMode(true);
        LinearLayout panel=new LinearLayout(app);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(app.dp(12),app.dp(4),app.dp(12),0);
        panel.setBackgroundColor(app.surface());
        shell.addView(panel);
        response=new TextView(app);
        response.setTextColor(app.accent());
        response.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.addView(response);
        displayAnswer();
        LinearLayout bar=new LinearLayout(app);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding(app.dp(12),app.dp(3),app.dp(4),app.dp(3));
        bar.setBackground(app.rounded(app.bg(),24));
        panel.addView(bar);
        input=new EditText(app);
        input.setSingleLine(true);
        input.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(800)});
        input.setTextSize(15);
        input.setTextColor(app.ink());
        input.setHintTextColor(app.accent());
        input.setHint(app.live.value("assistantHint"));
        input.setText(draft);
        input.setSelection(draft.length());
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        bar.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        Button send=new Button(app);
        send.setText("↑");
        send.setTextSize(22);
        send.setContentDescription("메시지 보내기");
        send.setMinWidth(0);send.setMinimumWidth(0);send.setPadding(0,0,0,0);
        send.setBackground(app.rounded(app.accent(),24));
        send.setTextColor(app.surface());
        bar.addView(send,new LinearLayout.LayoutParams(app.dp(48),app.dp(48)));
        send.setOnClickListener(v->submit());
        input.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_SEND || (event!=null && event.getKeyCode()==KeyEvent.KEYCODE_ENTER && event.getAction()==KeyEvent.ACTION_UP)){
                submit();return true;
            }
            return false;
        });
    }

    void reply(String message) {
        answer=message;
        if(!message.isEmpty())remember(false,message);
        displayAnswer();
    }

    private void displayAnswer(){
        response.setText(answer);
        response.setVisibility(answer.isEmpty() || app.tab==4?View.GONE:View.VISIBLE);
    }

    void finish(String message) {
        input.setText("");
        reply(message);
    }

    private void submit() {
        String raw=input.getText().toString().trim();
        if(raw.isEmpty())return;
        remember(true,raw);
        String text=input.getText().toString().trim().replaceFirst("[?.!？]+$","").trim();
        text=app.live.normalize(text);
        LocalDate date=app.day;
        for(String word:new String[]{"오늘","어제","내일"}) {
            if(text.startsWith(word)){
                date=LocalDate.now().plusDays(word.equals("오늘")?0:word.equals("어제")?-1:1);
                text=text.substring(word.length()).replaceFirst("^(의|은|는)?\\s*","");
                break;
            }
        }
        Matcher prefix=MEAL.matcher(text);
        int meal=-1;
        if(prefix.find()){
            meal=java.util.Arrays.asList(MealPlan.meals).indexOf(prefix.group(1));
            text=text.substring(prefix.end()).trim();
        }
        String question=text.replaceAll("\\s+","");
        boolean planned=question.matches("(?:(?:뭐|뭘|무엇을)먹(?:었어야|어야|기로)(?:했지|했어|하지|해|했더라|돼|되지|했나요|하나요)|(?:식단|메뉴|계획)(?:이|은|는|가)?(?:뭐야|뭐지|뭐였지|뭔가요|알려줘|보여줘)?)");
        boolean logged=question.matches("(?:(?:내가)?(?:뭐|뭘|무엇을)먹(?:었지|었어|었더라|었나요|었는지알려줘)|(?:섭취)?기록(?:보여줘|알려줘)?)");
        if((meal>=0 || question.startsWith("뭐") || question.startsWith("뭘")) && (planned || logged)){
            describeMeals(date,meal,planned);
            return;
        }
        Matcher energy=ENERGY.matcher(text);
        boolean nutrition=energy.find();
        if(text.matches(".*(주간|일주일|최근 한 주|최근 7일).*")){
            app.day=date;finish("");app.render();app.weekly();return;
        }
        if(text.matches(".*[0-9].*")){
            boolean estimate=nutrition;
            String foods=estimate?text.substring(0,energy.start()):text;
            foods=foods.replaceFirst("\\s*(먹었어요|먹었어|먹었다|먹음|기록해줘|기록해|기록)$","")
                    .replaceFirst("(의|은|는|이|가)$","").replaceAll("(그램|[gG]|ml)(?:이랑|하고|과|와|\\s+그리고)\\s*","$1, ").trim();
            new QuickLog(app).preview(date,meal,foods,estimate);
            return;
        }
        if(nutrition || text.matches(".*(얼마나 먹|얼마 먹|얼마 남).*")){
            // An unrecognised food without a weight needs clarification before estimating.
            String subject=nutrition?text.substring(0,energy.start()).trim():"";
            if(!subject.matches("(내|나의|총|섭취한|섭취|먹은|남은|하루|총 섭취|기록한|누적|목표|지금까지|지금까지 먹은|현재)?")){
                reply("음식의 영양을 계산하려면 ‘우유 200ml 칼로리’처럼 분량을 적어 주세요.");return;
            }
            summary(date,meal,text);return;
        }
        if(text.matches("(식단|기록|식단 기록|메뉴|계획)(\\s*(보여\\s*줘|열어\\s*줘|보기|확인|알려\\s*줘))?") || (text.isEmpty()&&!input.getText().toString().trim().isEmpty())){
            app.day=date;app.tab=text.contains("기록")?2:0;app.currentScroll=null;
            finish(date+" "+(app.tab==2?"기록":"식단")+"을 열었어요.");app.render();return;
        }
        if(text.matches(".*(먹었어|먹었어요|먹었다|먹음)$") || meal>=0){
            reply("음식과 분량을 함께 적어 주세요. 예를 들어 ‘점심 닭안심 150g 먹었어’처럼요.");return;
        }
        reply(HELP);
    }

    private void describeMeals(LocalDate date,int meal,boolean planned) {
        StringBuilder result=new StringBuilder(date.toString()).append(planned?" 식단 계획":" 실제 섭취 기록");
        for(int i=0;i<MealPlan.meals.length;i++){
            if(meal>=0 && meal!=i)continue;
            java.util.List<String> items=new java.util.ArrayList<>();
            if(planned){
                for(String line:MealPlan.activePlan(app.db,date,i)){
                    String[] fields=line.split("\\|");
                    if(fields.length==6)items.add(fields[0]+" "+fields[1]+"g");
                }
            }else{
                org.json.JSONArray rows=app.rows(date,i);
                for(int j=0;j<rows.length();j++){
                    org.json.JSONObject row=rows.optJSONObject(j);
                    if(row!=null)items.add(row.optString("name")+" "+app.fmt(row.optDouble("g"))+"g");
                }
            }
            result.append("\n").append(MealPlan.meals[i]).append(" · ");
            result.append(items.isEmpty()?(planned?"계획된 음식이 없어요.":"기록된 음식이 없어요."):String.join(", ",items));
        }
        finish(result.toString());
    }

    private void summary(LocalDate date,int meal,String query) {
        double[] total=new double[4];
        for(int i=0;i<MealPlan.meals.length;i++){
            if(meal>=0 && meal!=i) continue;
            double[] sums=app.sums(date,i);
            for(int j=0;j<4;j++)total[j]+=sums[j];
        }
        boolean remaining=query.contains("남")||query.contains("부족");
        if(remaining && meal>=0){reply("남은 목표는 하루 기준이에요. ‘오늘 남은 칼로리’로 물어보세요.");return;}
        String[] keys={"goal_k","goal_p","goal_c","goal_f"};
        float[] defaults={2000,150,215,60};
        if(remaining)for(int j=0;j<4;j++)total[j]=Math.max(0,app.db.getFloat(keys[j],defaults[j])-total[j]);
        String value=app.nutrition(total);
        String[] names={"열량","단백질","탄수화물","지방"};
        for(int i=0;i<4;i++)if(query.contains(names[i]) || (i==0 && query.matches(".*(칼로리|kcal).*"))){
            value=names[i]+" "+app.fmt(total[i])+(i==0?" kcal":"g");break;
        }
        finish(date+" "+(meal<0?"하루":MealPlan.meals[meal])+(remaining?" 남은 목표 · ":" 기록 합계 · ")+value);
    }
}
