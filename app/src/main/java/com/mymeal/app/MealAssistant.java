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

    MealAssistant(MainActivity app, Bundle state) {
        this.app=app;
        draft=state==null?"":state.getString("assistantDraft","");
        answer=state==null?"":state.getString("assistantAnswer","");
    }

    void saveState(Bundle state) {
        state.putString("assistantDraft",input.getText().toString());
        state.putString("assistantAnswer",answer);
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
        reply(answer);
        LinearLayout bar=new LinearLayout(app);
        panel.addView(bar);
        input=new EditText(app);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(app.ink());
        input.setHintTextColor(app.accent());
        input.setHint(app.live.value("assistantHint"));
        input.setText(draft);
        input.setSelection(draft.length());
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        bar.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        Button send=new Button(app);
        send.setText("보내기");
        bar.addView(send);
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
        response.setText(message);
        response.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
    }

    void finish(String message) {
        input.setText("");
        reply(message);
    }

    private void submit() {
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
