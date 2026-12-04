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
 SharedPreferences db; LinearLayout root; LocalDate day=LocalDate.now(); TextView total;
 String[] meals={"아침","점심","간식","저녁"};
 String[][] plans={{"오트밀|60|389|17|66|7","우유|250|61|3.2|4.8|3.3","무가당 요거트|100|63|5|7|1.6","블루베리|100|57|0.7|14|0.3","아몬드|20|579|21|22|50","계란|100|143|13|1|10"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0"},{"무가당 요거트|150|63|5|7|1.6","블루베리|100|57|0.7|14|0.3"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0","계란|50|143|13|1|10"}};
 public void onCreate(Bundle b){super.onCreate(b);db=getSharedPreferences("meals",0);render();}
 JSONArray rows(int m){try{return new JSONArray(db.getString(day+":"+m,"[]"));}catch(Exception e){return new JSONArray();}}
 void save(int m,JSONArray a){db.edit().putString(day+":"+m,a.toString()).apply();render();}
 JSONObject food(String name,double g,double k,double p,double c,double f){JSONObject o=new JSONObject();try{o.put("name",name);o.put("g",g);o.put("k",k);o.put("p",p);o.put("c",c);o.put("f",f);o.put("time",System.currentTimeMillis());}catch(Exception e){}return o;}
 TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(28,42,38));t.setPadding(8,12,8,12);root.addView(t);return t;}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);root.addView(b);b.setOnClickListener(v->r.run());}
 String fmt(double x){return String.format(Locale.KOREA,"%.1f",x);}
 void render(){ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,48,24,48);root.setBackgroundColor(Color.rgb(247,250,247));scroll.addView(root);setContentView(scroll);label("myMEAL · 식단",28);label(day.toString(),20);button("이전 날짜",()->{day=day.minusDays(1);render();});button("다음 날짜",()->{day=day.plusDays(1);render();});double k=0,p=0,c=0,f=0;for(int m=0;m<4;m++){JSONArray a=rows(m);for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;k+=o.optDouble("k",0);p+=o.optDouble("p",0);c+=o.optDouble("c",0);f+=o.optDouble("f",0);}}label(fmt(k)+" kcal / 2000 kcal\n단백질 "+fmt(p)+"g · 탄수화물 "+fmt(c)+"g · 지방 "+fmt(f)+"g",20);label("영양값은 추정치이며 목표는 설정 예시입니다.",13);
 for(int m=0;m<4;m++){final int meal=m;label(meals[m],23);for(String plan:plans[m]){String[] x=plan.split("\\|");button("+ "+x[0]+" "+x[1]+"g",()->edit(meal,-1,x));}button("직접 음식 추가",()->edit(meal,-1,new String[]{"","100","0","0","0","0"}));JSONArray a=rows(m);for(int i=0;i<a.length();i++){final int idx=i;JSONObject o=a.optJSONObject(i);if(o==null)continue;button("✓ "+o.optString("name")+" "+fmt(o.optDouble("g"))+"g · "+fmt(o.optDouble("k"))+" kcal",()->new AlertDialog.Builder(this).setTitle(o.optString("name")).setItems(new String[]{"수정","삭제"},(d,w)->{if(w==1){JSONArray arr=rows(meal);arr.remove(idx);save(meal,arr);}else{double g=o.optDouble("g",100),scale=g>0?100/g:1;edit(meal,idx,new String[]{o.optString("name"),""+g,""+o.optDouble("k")*scale,""+o.optDouble("p")*scale,""+o.optDouble("c")*scale,""+o.optDouble("f")*scale});}}).show());}}}
 void edit(int m,int idx,String[] values){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,8,24,8);String[] names={"음식 이름","섭취량 g (우유는 ml 근사)","100g당 kcal","100g당 단백질 g","100g당 탄수화물 g","100g당 지방 g"};EditText[] fields=new EditText[6];for(int i=0;i<6;i++){TextView t=new TextView(this);t.setText(names[i]);l.addView(t);fields[i]=new EditText(this);fields[i].setText(values[i]);if(i>0)fields[i].setInputType(8194);l.addView(fields[i]);}ScrollView s=new ScrollView(this);s.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("실제 섭취 기록").setView(s).setNegativeButton("취소",null).setPositiveButton("저장",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{String n=fields[0].getText().toString().trim();double[] z=new double[5];for(int i=0;i<5;i++){z[i]=Double.parseDouble(fields[i+1].getText().toString());if(!Double.isFinite(z[i])||z[i]<0)throw new Exception();}if(n.isEmpty()||z[0]<=0)throw new Exception();JSONArray a=rows(m);JSONObject o=food(n,z[0],z[1]*z[0]/100,z[2]*z[0]/100,z[3]*z[0]/100,z[4]*z[0]/100);if(idx<0)a.put(o);else a.put(idx,o);save(m,a);d.dismiss();}catch(Exception e){Toast.makeText(this,"음식 이름과 유효한 영양값을 입력하세요",Toast.LENGTH_SHORT).show();}}));d.show();}
}
