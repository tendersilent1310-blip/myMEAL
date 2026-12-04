package com.mymeal.app;
import android.app.*;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.widget.*;
import android.view.View;
import java.time.LocalDate;
import java.util.Locale;
import org.json.*;
public class MainActivity extends Activity {
 SharedPreferences db; LinearLayout root; LocalDate day=LocalDate.now(); TextView total; ScrollView currentScroll;
 String[] meals={"아침","점심","간식","저녁"};
 String[][] plans={{"오트밀|60|389|17|66|7","우유|250|61|3.2|4.8|3.3","무가당 요거트|100|63|5|7|1.6","블루베리|100|57|0.7|14|0.3","아몬드|20|579|21|22|50","계란|100|143|13|1|10"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0"},{"무가당 요거트|150|63|5|7|1.6","블루베리|100|57|0.7|14|0.3"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0","계란|50|143|13|1|10"}};
 public void onCreate(Bundle b){super.onCreate(b);db=getSharedPreferences("meals",0);render();}
 JSONArray rows(int m){try{return new JSONArray(db.getString(day+":"+m,"[]"));}catch(Exception e){return new JSONArray();}}
 void save(int m,JSONArray a){db.edit().putString(day+":"+m,a.toString()).apply();render();}
 JSONObject food(String name,double g,double k,double p,double c,double f){JSONObject o=new JSONObject();try{o.put("name",name);o.put("g",g);o.put("k",k);o.put("p",p);o.put("c",c);o.put("f",f);o.put("time",System.currentTimeMillis());}catch(Exception e){}return o;}
 TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(ink());t.setPadding(8,12,8,12);root.addView(t);return t;}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);root.addView(b);b.setOnClickListener(v->r.run());}
 String fmt(double x){return String.format(Locale.KOREA,"%.1f",x);}

 int tab=0; boolean[] expanded=new boolean[4]; boolean snack=false;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int ink(){return dark()?0xffeeeeee:0xff202020;}
 boolean dark(){return (getResources().getConfiguration().uiMode&48)==32;}
 int bg(){return dark()?0xff202921:0xfffffaf0;}
 void link(LinearLayout parent,String name,Runnable action){TextView t=new TextView(this);t.setText(name);t.setTextSize(14);t.setTextColor(ink());t.setGravity(17);t.setPadding(dp(10),dp(14),dp(10),dp(14));parent.addView(t,new LinearLayout.LayoutParams(-2,-2));t.setOnClickListener(v->action.run());}
 void rule(){View v=new View(this);v.setBackgroundColor(dark()?0xff383838:0xffe8e8e8);root.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
 double[] sums(int m){double[] z=new double[4];JSONArray a=rows(m);for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null){String[] keys={"k","p","c","f"};for(int j=0;j<4;j++)z[j]+=o.optDouble(keys[j],0);}}return z;}
 String nutrition(double[] z){return fmt(z[0])+" kcal · 단백질 "+fmt(z[1])+"g · 탄수화물 "+fmt(z[2])+"g · 지방 "+fmt(z[3])+"g";}
 void render(){int oldY=currentScroll==null?0:currentScroll.getScrollY();LinearLayout shell=new LinearLayout(this);shell.setOrientation(1);shell.setBackgroundColor(bg());
 if(android.os.Build.VERSION.SDK_INT>=30){
    getWindow().setDecorFitsSystemWindows(false);
    shell.setOnApplyWindowInsetsListener((view,insets)->{
        android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
        view.setPadding(bars.left,bars.top,bars.right,bars.bottom);
        return insets;
    });
 }else shell.setFitsSystemWindows(true);
 ScrollView scroll=new ScrollView(this);currentScroll=scroll;root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(12),dp(20),dp(20));scroll.addView(root);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout nav=new LinearLayout(this);String[] tabs={"식단","냉장고","기록","설정"};for(int i=0;i<4;i++){final int t=i;TextView v=new TextView(this);v.setText(tabs[i]);v.setTextColor(ink());v.setTextSize(13);v.setGravity(17);v.setPadding(0,dp(18),0,dp(18));if(tab==i){v.setTypeface(null,1);v.setBackgroundColor(dark()?0xff40563e:0xffdeedcd);}nav.addView(v,new LinearLayout.LayoutParams(0,-2,1));v.setOnClickListener(w->{tab=t;currentScroll=null;render();});}shell.addView(nav);setContentView(shell);scroll.post(()->scroll.scrollTo(0,oldY));header();
 if(tab==3){label("설정",22);button("영양 목표 설정",()->goals());button("백업 내보내기",()->backup(false));button("백업 복원",()->backup(true));button("Notion 연결 설정",this::configureNotion);return;}
 if(tab==1){pantry();for(int m=0;m<4;m++){final int meal=m;button(meals[m]+" 계획 편집",()->planEdit(meal));}return;}
 LinearLayout date=new LinearLayout(this);link(date,"‹",()->{day=day.minusDays(1);render();});TextView dt=new TextView(this);dt.setText(day.toString());dt.setTextColor(ink());dt.setGravity(17);date.addView(dt,new LinearLayout.LayoutParams(0,dp(48),1));dt.setOnClickListener(v->new DatePickerDialog(this,(w,y,mo,d)->{day=LocalDate.of(y,mo+1,d);render();},day.getYear(),day.getMonthValue()-1,day.getDayOfMonth()).show());link(date,"›",()->{day=day.plusDays(1);render();});root.addView(date);rule();
 if(tab==2){double[] z=new double[4];for(int m=0;m<4;m++){double[] q=sums(m);for(int j=0;j<4;j++)z[j]+=q[j];}label("섭취 기록",22);review(z);label(nutrition(z),16);label("남은 목표: "+fmt(Math.max(0,db.getFloat("goal_k",2000)-z[0]))+" kcal · 단백질 "+fmt(Math.max(0,db.getFloat("goal_p",150)-z[1]))+"g",14);button("최근 7일 통계",()->weekly());button("선택한 날짜를 Notion에 보내기",this::exportToNotion);}
 for(int m:new int[]{0,1,3,2}){final int meal=m;JSONArray arr=rows(m);if(m==2&&!snack&&arr.length()==0&&tab==0)continue;label(meals[m],22).setTypeface(null,1);
 if(tab==0)for(String plan:activePlan(m)){String[] x=plan.split("\\|");if(x.length!=6)continue;int found=-1;for(int j=0;j<arr.length();j++){JSONObject o=arr.optJSONObject(j);if(o!=null&&x[0].equals(o.optString("planName"))){found=j;break;}}final int idx=found;JSONObject actual=idx<0?null:arr.optJSONObject(idx);LinearLayout line=new LinearLayout(this);CheckBox check=new CheckBox(this);check.setTextColor(ink());String foodLabel=actual==null?x[0]+"  "+x[1]+"g":actual.optString("name")+"  "+fmt(actual.optDouble("g"))+"g";check.setContentDescription(foodLabel+" 섭취 체크");check.setChecked(idx>=0);line.addView(check);TextView name=new TextView(this);name.setText(foodLabel);name.setTextColor(ink());name.setGravity(19);name.setMinHeight(dp(48));line.addView(name,new LinearLayout.LayoutParams(0,-2,1));name.setOnClickListener(v->details(actual,x));link(line,"⋯",()->new AlertDialog.Builder(this).setItems(new String[]{"섭취량 수정","대체 음식"},(d,w)->{if(w==1)chooseFood(meal,idx,x[0]);else if(idx<0)edit(meal,-1,x,x[0]);else editExisting(meal,idx);}).show());root.addView(line);check.setOnCheckedChangeListener((v,on)->{JSONArray a=rows(meal);if(on){double g=Double.parseDouble(x[1]);JSONObject o=food(x[0],g,Double.parseDouble(x[2])*g/100,Double.parseDouble(x[3])*g/100,Double.parseDouble(x[4])*g/100,Double.parseDouble(x[5])*g/100);try{o.put("planName",x[0]);}catch(Exception e){return;}a.put(o);}else if(idx>=0)a.remove(idx);save(meal,a);});}
 for(int j=0;j<arr.length();j++){final int idx=j;JSONObject o=arr.optJSONObject(j);if(o==null)continue;boolean linked=false;for(String p:activePlan(m))if(p.split("\\|")[0].equals(o.optString("planName")))linked=true;if(tab==0&&linked)continue;LinearLayout line=new LinearLayout(this);link(line,"✓ "+o.optString("name")+" "+fmt(o.optDouble("g"))+"g",()->details(o,null));link(line,"수정",()->editExisting(meal,idx));link(line,"삭제",()->{JSONArray a=rows(meal);a.remove(idx);save(meal,a);});root.addView(line);}
 LinearLayout actions=new LinearLayout(this);link(actions,expanded[m]?"영양정보 접기":"영양정보 자세히 보기",()->{expanded[meal]=!expanded[meal];render();});link(actions,"+ 음식 기록",()->chooseFood(meal,-1,null));root.addView(actions);if(expanded[m]||tab==2)label("실제 섭취: "+nutrition(sums(m)),14);rule();}
 if(tab==0&&!snack)button("+ 간식 표시",()->{snack=true;render();});}
 void header() {
    LinearLayout banner = new LinearLayout(this);
    banner.setGravity(19);
    banner.setPadding(dp(16), dp(4), dp(8), dp(4));
    android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
    shape.setCornerRadius(dp(22));
    shape.setColor(dark() ? 0xff334736 : 0xffe5efd7);
    banner.setBackground(shape);
    TextView title = new TextView(this);
    title.setText("myMEAL");
    title.setTextSize(30);
    title.setTextColor(ink());
    title.setTypeface(android.graphics.Typeface.SERIF, 1);
    banner.addView(title, new LinearLayout.LayoutParams(0,-2,1));
    ImageView carrot = new ImageView(this);
    carrot.setImageResource(R.drawable.garden);
    banner.addView(carrot,new LinearLayout.LayoutParams(dp(84),dp(72)));
    root.addView(banner);
 }

 void details(JSONObject item, String[] plan) {
    double grams = item == null ? Double.parseDouble(plan[1]) : item.optDouble("g");
    double[] values = new double[4];
    String[] keys = {"k","p","c","f"};
    for(int i=0;i<4;i++) values[i] = item == null ? Double.parseDouble(plan[i+2])*grams/100 : item.optDouble(keys[i]);
    new AlertDialog.Builder(this).setTitle(item == null ? plan[0] : item.optString("name"))
        .setMessage(fmt(grams)+"g 기준 · 추정 영양값\n\n"+nutrition(values).replace(" · ","\n"))
        .setPositiveButton("닫기",null).show();
 }

 SharedPreferences journal(){return getSharedPreferences("garden", MODE_PRIVATE);}

 void pantry(){
    label("내 냉장고",22);
    String saved = journal().getString("pantry","");
    EditText input = new EditText(this);
    input.setHint("재료를 쉼표로 구분해 넣으세요");
    input.setText(saved);
    root.addView(input);
    button("저장하고 식단 추천받기",()->{
        java.util.LinkedHashSet<String> items = new java.util.LinkedHashSet<>();
        for(String raw:input.getText().toString().split("[,，\n]")) if(!raw.trim().isEmpty()) items.add(raw.trim());
        journal().edit().putString("pantry",String.join(", ",items)).apply();
        if(items.isEmpty()){render();return;}
        java.util.List<String> ingredients = new java.util.ArrayList<>(items);
        int offset = Math.floorMod(journal().getInt("rotation",0),ingredients.size());
        java.util.Collections.rotate(ingredients,-offset);
        String[] dishes={"한 그릇 식단","곁들임 식단","간단 식단"};
        StringBuilder suggestion=new StringBuilder();
        for(int i=0;i<3;i++){
            String first=ingredients.get(i%ingredients.size());
            suggestion.append(new String[]{"아침","점심","저녁"}[i]).append(" · ").append(first);
            if(ingredients.size()>1) suggestion.append(" + ").append(ingredients.get((i+1)%ingredients.size()));
            suggestion.append(" ").append(dishes[(i+offset)%3]).append("\n");
        }
        journal().edit().putInt("rotation",offset+1).putString("suggestion",suggestion.toString()).apply();
        render();
    });
    if(!saved.isEmpty()) label(journal().getString("suggestion",""),16);
    if(!saved.isEmpty()) button("추천 재료를 세 끼 계획에 적용",()->applyPantry(saved));
    button("기본 음식 목록에서 고르기",this::ingredients);
 }

 void applyPantry(String saved) {
    java.util.LinkedHashMap<String,String> known = new java.util.LinkedHashMap<>();
    for(String recipe:catalog()) known.put(recipe.substring(0,recipe.indexOf('|')),recipe);
    for(int meal=0;meal<4;meal++) for(String recipe:activePlan(meal))
        known.put(recipe.substring(0,recipe.indexOf('|')),recipe);
    java.util.List<String> items = new java.util.ArrayList<>(java.util.Arrays.asList(saved.split(", ")));
    for(String name:items) if(!known.containsKey(name)){
        new AlertDialog.Builder(this).setTitle(name+" 영양값이 필요해요")
            .setMessage("끼니 계획 편집에서 이 재료의 중량과 영양 정보를 먼저 등록해 주세요.")
            .setPositiveButton("닫기",null).show();
        return;
    }
    java.util.Collections.rotate(items,-Math.floorMod(journal().getInt("rotation",1)-1,items.size()));
    new AlertDialog.Builder(this).setTitle("세 끼 계획 바꾸기")
        .setMessage(journal().getString("suggestion","")+"\n기존 아침·점심·저녁 계획을 교체할까요?")
        .setNegativeButton("취소",null).setPositiveButton("적용",(dialog,which)->{
            SharedPreferences.Editor changes=db.edit();
            int[] meals={0,1,3};
            for(int i=0;i<3;i++){
                String plan=known.get(items.get(i%items.size()));
                if(items.size()>1) plan+="\n"+known.get(items.get((i+1)%items.size()));
                changes.putString("plan_"+meals[i],plan);
            }
            changes.apply();
            tab=0;currentScroll=null;render();
        }).show();
 }

 void review(double[] sums){
    String key="note_"+day;
    int mealsRecorded=0;
    for(int i=0;i<4;i++) if(rows(i).length()>0) mealsRecorded++;
    String progress="기록한 끼니 "+mealsRecorded+"개 · 열량 목표 대비 "+
            Math.round(100*sums[0]/db.getFloat("goal_k",2000))+"%";
    label(progress,16);
    String note=journal().getString(key,"");
    if(!note.isEmpty()) label(note,16);
    button("오늘 힘들었던 점 기록",()->{
        EditText input=new EditText(this);
        input.setHint("예: 야근으로 저녁 준비가 힘들었어요");
        input.setText(note);
        new AlertDialog.Builder(this).setTitle(day+" 회고").setView(input)
            .setNegativeButton("취소",null).setPositiveButton("저장",(d,w)->{
                journal().edit().putString(key,input.getText().toString().trim()).apply();render();
            }).show();
    });
    button("ChatGPT에 개선점 물어보기",()->{
        String prompt=day+" 식단 기록: "+progress+"\n"+nutrition(sums)+"\n힘들었던 점: "+note+"\n내일 시도할 작은 개선점 두 가지를 제안해줘.";
        new AlertDialog.Builder(this).setTitle("공유할 내용").setMessage(prompt)
            .setNeutralButton("복사",(d,w)->{
                android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("식단 상담",prompt));
                Toast.makeText(this,"ChatGPT 대화에 붙여넣으세요.",Toast.LENGTH_LONG).show();
            }).setNegativeButton("취소",null).setPositiveButton("공유 앱 선택",(d,w)->{
                android.content.Intent share=new android.content.Intent(android.content.Intent.ACTION_SEND);
                share.setType("text/plain");share.putExtra(android.content.Intent.EXTRA_TEXT,prompt);
                startActivity(android.content.Intent.createChooser(share,"ChatGPT로 공유"));
            }).show();
    });
 }
 void editExisting(int m,int idx){JSONObject o=rows(m).optJSONObject(idx);if(o==null)return;double g=o.optDouble("g",100),scale=100/g;edit(m,idx,new String[]{o.optString("name"),""+g,""+o.optDouble("k")*scale,""+o.optDouble("p")*scale,""+o.optDouble("c")*scale,""+o.optDouble("f")*scale});}
 String[] catalog(){java.util.LinkedHashMap<String,String> map=new java.util.LinkedHashMap<>();for(String[] meal:plans)for(String p:meal)map.put(p.split("\\|")[0],p);map.put("돼지 앞다리살","돼지 앞다리살|150|170|20|0|10");return map.values().toArray(new String[0]);}
 void chooseFood(int m,int idx,String planName){String[] foods=catalog(),names=new String[foods.length+1];for(int i=0;i<foods.length;i++)names[i]=foods[i].split("\\|")[0];names[foods.length]="직접 입력";new AlertDialog.Builder(this).setTitle("음식 선택 (영양값 추정)").setItems(names,(d,w)->edit(m,idx,w==foods.length?new String[]{"","100","","","",""}:foods[w].split("\\|"),planName)).show();}
 void ingredients(){String[] foods=catalog(),names=new String[foods.length];boolean[] selected=new boolean[foods.length];for(int i=0;i<foods.length;i++)names[i]=foods[i].split("\\|")[0];new AlertDialog.Builder(this).setTitle("보유 재료 선택").setMultiChoiceItems(names,selected,(d,i,on)->selected[i]=on).setNegativeButton("취소",null).setPositiveButton("계획 초안 만들기",(d,w)->{java.util.ArrayList<String> picked=new java.util.ArrayList<>();for(int i=0;i<foods.length;i++)if(selected[i])picked.add(foods[i]);if(picked.isEmpty())return;StringBuilder[] out={new StringBuilder(),new StringBuilder(),new StringBuilder()};for(int i=0;i<picked.size();i++){StringBuilder b=out[i%3];if(b.length()>0)b.append("\n");b.append(picked.get(i));}new AlertDialog.Builder(this).setTitle("식단 초안 적용").setMessage("선택 재료를 세 끼에 나눈 초안입니다. 영양 목표 최적화는 아직 지원하지 않습니다. 기존 계획을 교체하며 실제 기록은 유지합니다.").setNegativeButton("취소",null).setPositiveButton("적용",(v,k)->{db.edit().putString("plan_0",out[0].toString()).putString("plan_1",out[1].toString()).putString("plan_3",out[2].toString()).apply();tab=0;render();}).show();}).show();}
 String[] activePlan(int m){String saved=db.getString("plan_"+m,null);return saved==null?plans[m]:saved.isEmpty()?new String[0]:saved.split("\\n");}
 void planEdit(int m){EditText field=new EditText(this);field.setMinLines(5);field.setText(String.join("\n",activePlan(m)));AlertDialog d=new AlertDialog.Builder(this).setTitle(meals[m]+" 계획 편집").setMessage("한 줄에 음식|중량g|100g당 kcal|단백질|탄수화물|지방. 기존 섭취 기록은 유지됩니다.").setView(field).setNegativeButton("취소",null).setNeutralButton("기본값 복원",(v,w)->{db.edit().remove("plan_"+m).apply();render();}).setPositiveButton("저장",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{String raw=field.getText().toString().trim();java.util.HashSet<String> names=new java.util.HashSet<>();if(!raw.isEmpty())for(String line:raw.split("\\n")){String[] x=line.split("\\|",-1);if(x.length!=6||x[0].trim().isEmpty()||!names.add(x[0]))throw new Exception();double[] n=new double[5];for(int i=0;i<5;i++){n[i]=Double.parseDouble(x[i+1]);if(!Double.isFinite(n[i])||n[i]<0)throw new Exception();}if(n[0]<=0||n[0]>10000||n[1]>1000||n[2]+n[3]+n[4]>101||n[2]>100||n[3]>100||n[4]>100)throw new Exception();}db.edit().putString("plan_"+m,raw).apply();d.dismiss();render();}catch(Exception e){Toast.makeText(this,"형식, 중복 이름 또는 영양값을 확인하세요",Toast.LENGTH_LONG).show();}}));d.show();}
 private static final java.util.concurrent.atomic.AtomicBoolean notionBusy =
        new java.util.concurrent.atomic.AtomicBoolean();

 private void configureNotion() {
    NotionExport notion = new NotionExport(this);
    LinearLayout fields = new LinearLayout(this);
    fields.setOrientation(LinearLayout.VERTICAL);
    fields.setPadding(dp(24), 0, dp(24), 0);
    EditText source = new EditText(this);
    source.setSingleLine();
    source.setHint("데이터 소스 ID");
    source.setText(notion.source());
    fields.addView(source);
    EditText token = new EditText(this);
    token.setSingleLine();
    token.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
    token.setHint("Notion 내부 통합 토큰");
    fields.addView(token);

    AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Notion 연결")
            .setMessage("통합에 식단 데이터베이스 접근 권한을 주세요. 이름(제목)과 식단(텍스트) 속성이 필요합니다.")
            .setView(fields)
            .setNegativeButton("취소", null)
            .setNeutralButton("연결 해제", (d, w) -> {
                if (!notionBusy.get()) notion.disconnect();
            })
            .setPositiveButton("저장", null)
            .create();
    dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w -> {
        if (notionBusy.get()) {
            source.setError("전송이 끝난 뒤 다시 시도하세요.");
            return;
        }
        try {
            notion.configure(source.getText().toString().trim(), token.getText().toString().trim());
            dialog.dismiss();
        } catch (IllegalArgumentException e) {
            source.setError(e.getMessage());
        } catch (Exception e) {
            source.setError("Notion 연결 정보를 저장하지 못했습니다.");
        }
    }));
    dialog.show();
 }

 private void exportToNotion() {
    NotionExport notion = new NotionExport(this);
    if (notion.source().isEmpty()) {
        configureNotion();
        return;
    }
    String date = day.toString();
    StringBuilder report = new StringBuilder();
    for (int meal : new int[]{0, 1, 3, 2}) {
        JSONArray items = rows(meal);
        if (items.length() == 0) continue;
        if (report.length() > 0) report.append("\n");
        report.append(meals[meal]).append("\n");
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null) continue;
            report.append("• ").append(item.optString("name")).append(" · ")
                    .append(fmt(item.optDouble("g", 0))).append("g").append("\n");
        }
        report.append(nutrition(sums(meal))).append("\n");
    }
    String summary = report.length() == 0 ? "식단 기록 없음" : report.toString();
    new AlertDialog.Builder(this).setTitle(date + " 식단 보내기")
            .setMessage("해당 날짜의 음식과 영양 정보를 연결한 Notion 데이터베이스에 저장합니다. 같은 날짜의 기존 식단은 이 내용으로 갱신됩니다.")
            .setNegativeButton("취소", null)
            .setPositiveButton("보내기", (d, w) -> {
                if (!notionBusy.compareAndSet(false, true)) {
                    Toast.makeText(this, "이미 전송 중입니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
                new Thread(() -> {
                    String message;
                    try {
                        notion.send(date, summary);
                        message = "Notion에 저장했습니다.";
                    } catch (java.io.IOException e) {
                        message = "Notion 전송 실패. 연결 및 데이터베이스 설정을 확인하세요.";
                    } catch (Exception e) {
                        message = "Notion 설정을 확인하고 다시 시도하세요.";
                    } finally {
                        notionBusy.set(false);
                    }
                    String status = message;
                    runOnUiThread(() -> Toast.makeText(this, status, Toast.LENGTH_LONG).show());
                }, "notion-export").start();
            }).show();
 }

 void backup(boolean restore){android.content.Intent i=new android.content.Intent(restore?android.content.Intent.ACTION_OPEN_DOCUMENT:android.content.Intent.ACTION_CREATE_DOCUMENT);i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.setType("application/json");if(!restore)i.putExtra(android.content.Intent.EXTRA_TITLE,"mymeal-backup.json");startActivityForResult(i,restore?702:701);}
 @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;try{if(request==701){JSONObject out=new JSONObject();out.put("version",1);out.put("data",new JSONObject(db.getAll()));try(java.io.OutputStream stream=getContentResolver().openOutputStream(data.getData(),"wt")){if(stream==null)throw new Exception();stream.write(out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}Toast.makeText(this,"백업 저장 완료",Toast.LENGTH_SHORT).show();}else if(request==702){java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();try(java.io.InputStream stream=getContentResolver().openInputStream(data.getData())){if(stream==null)throw new Exception();byte[] buf=new byte[8192];int n;while((n=stream.read(buf))!=-1){if(bytes.size()+n>10000000)throw new Exception();bytes.write(buf,0,n);}}JSONObject out=new JSONObject(bytes.toString("UTF-8"));if(out.getInt("version")!=1)throw new Exception();JSONObject values=out.getJSONObject("data");SharedPreferences.Editor e=db.edit().clear();java.util.Iterator<String> it=values.keys();while(it.hasNext()){String key=it.next();if(key.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}:[0-3]")){LocalDate.parse(key.substring(0,10));JSONArray arr=new JSONArray(values.getString(key));for(int j=0;j<arr.length();j++){JSONObject item=arr.getJSONObject(j);if(item.getString("name").trim().isEmpty())throw new Exception();for(String k:new String[]{"g","k","p","c","f"}){double n=item.getDouble(k);if(!Double.isFinite(n)||n<0||(k.equals("g")&&n<=0))throw new Exception();}}e.putString(key,arr.toString());}else if(key.matches("goal_[kpcf]")){float n=(float)values.getDouble(key);if(!Float.isFinite(n)||n<=0||n>10000)throw new Exception();e.putFloat(key,n);}else if(key.matches("plan_[0-3]")){String raw=values.getString(key);if(!raw.isEmpty())for(String line:raw.split("\\n")){String[] x=line.split("\\\\|",-1);if(x.length!=6||x[0].trim().isEmpty())throw new Exception();for(int j=1;j<6;j++){double n=Double.parseDouble(x[j]);if(!Double.isFinite(n)||n<0||(j==1&&n<=0))throw new Exception();}}e.putString(key,raw);}else throw new Exception();}new AlertDialog.Builder(this).setTitle("백업 복원").setMessage("현재 기록과 설정을 백업 내용으로 교체합니다. 계속할까요?").setNegativeButton("취소",null).setPositiveButton("복원",(v,w)->{if(e.commit()){render();Toast.makeText(this,"복원 완료",Toast.LENGTH_SHORT).show();}else Toast.makeText(this,"저장 실패",Toast.LENGTH_LONG).show();}).show();}}catch(Exception e){Toast.makeText(this,"백업 파일을 처리할 수 없습니다",Toast.LENGTH_LONG).show();}}
 void goals(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,8,24,8);String[] names={"칼로리 kcal","단백질 g","탄수화물 g","지방 g"},keys={"goal_k","goal_p","goal_c","goal_f"};float[] defaults={2000,150,215,60};EditText[] fields=new EditText[4];for(int i=0;i<4;i++){TextView t=new TextView(this);t.setText(names[i]);l.addView(t);fields[i]=new EditText(this);fields[i].setInputType(8194);fields[i].setText(""+db.getFloat(keys[i],defaults[i]));l.addView(fields[i]);}AlertDialog d=new AlertDialog.Builder(this).setTitle("하루 영양 목표").setView(l).setNegativeButton("취소",null).setPositiveButton("저장",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{float[] values=new float[4];for(int i=0;i<4;i++){values[i]=Float.parseFloat(fields[i].getText().toString());if(!Float.isFinite(values[i])||values[i]<=0||values[i]>(i==0?10000:2000))throw new Exception();}SharedPreferences.Editor e=db.edit();for(int i=0;i<4;i++)e.putFloat(keys[i],values[i]);e.apply();d.dismiss();render();}catch(Exception e){Toast.makeText(this,"유효한 목표값을 입력하세요",Toast.LENGTH_SHORT).show();}}));d.show();}
 void weekly(){StringBuilder report=new StringBuilder();double[] sum=new double[4];int recorded=0;String[] keys={"k","p","c","f"};for(int offset=6;offset>=0;offset--){LocalDate date=day.minusDays(offset);double[] daily=new double[4];boolean has=false;for(int m=0;m<4;m++){try{JSONArray arr=new JSONArray(db.getString(date+":"+m,"[]"));for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item==null)continue;has=true;for(int j=0;j<4;j++)daily[j]+=item.optDouble(keys[j],0);}}catch(JSONException e){}}if(has){recorded++;for(int j=0;j<4;j++)sum[j]+=daily[j];}report.append(date).append(" : ").append(has?fmt(daily[0])+" kcal":"기록 없음").append("\n");}report.append("\n기록일 "+recorded+"/7일");if(recorded>0)report.append("\n기록일 평균 "+fmt(sum[0]/recorded)+" kcal\n단백질 "+fmt(sum[1]/recorded)+"g · 탄수화물 "+fmt(sum[2]/recorded)+"g · 지방 "+fmt(sum[3]/recorded)+"g");new AlertDialog.Builder(this).setTitle("선택 날짜까지 최근 7일").setMessage(report.toString()).setPositiveButton("닫기",null).show();}
 void edit(int m,int idx,String[] values){edit(m,idx,values,null);}
 void edit(int m,int idx,String[] values,String planName){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,8,24,8);String[] names={"음식 이름","섭취량 g (우유는 ml 근사)","100g당 kcal","100g당 단백질 g","100g당 탄수화물 g","100g당 지방 g"};EditText[] fields=new EditText[6];for(int i=0;i<6;i++){TextView t=new TextView(this);t.setText(names[i]);l.addView(t);fields[i]=new EditText(this);fields[i].setText(values[i]);if(i>0)fields[i].setInputType(8194);l.addView(fields[i]);}ScrollView s=new ScrollView(this);s.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("실제 섭취 기록").setView(s).setNegativeButton("취소",null).setPositiveButton("저장",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{String n=fields[0].getText().toString().trim();double[] z=new double[5];for(int i=0;i<5;i++){z[i]=Double.parseDouble(fields[i+1].getText().toString());if(!Double.isFinite(z[i])||z[i]<0)throw new Exception();}if(n.isEmpty()||z[0]<=0||z[0]>10000||z[1]>1000||z[2]>100||z[3]>100||z[4]>100||z[2]+z[3]+z[4]>101)throw new Exception();JSONArray a=rows(m);JSONObject o=food(n,z[0],z[1]*z[0]/100,z[2]*z[0]/100,z[3]*z[0]/100,z[4]*z[0]/100);if(planName!=null)o.put("planName",planName);if(idx<0)a.put(o);else {JSONObject previous=a.optJSONObject(idx);if(previous!=null){o.put("time",previous.optLong("time",System.currentTimeMillis()));if(previous.has("planName"))o.put("planName",previous.optString("planName"));}a.put(idx,o);}save(m,a);d.dismiss();}catch(Exception e){Toast.makeText(this,"음식 이름과 유효한 영양값을 입력하세요",Toast.LENGTH_SHORT).show();}}));d.show();}
}
