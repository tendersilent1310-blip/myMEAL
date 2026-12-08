package com.mymeal.app;
import android.content.SharedPreferences;
import java.time.LocalDate;

final class MealPlan {
 static final String[] meals={"아침","점심","간식","저녁"};
 static final String[][] plans={{"오트밀|60|389|17|66|7","우유|250|61|3.2|4.8|3.3","무가당 요거트|100|63|5|7|1.6","블루베리|100|57|0.7|14|0.3","아몬드|20|579|21|22|50","계란|100|143|13|1|10"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0"},{"무가당 요거트|150|63|5|7|1.6","블루베리|100|57|0.7|14|0.3"},{"잡곡밥|200|150|3|32|1","닭안심|200|120|23|0|3","샐러드|150|25|1|5|0","계란|50|143|13|1|10"}};
 static String[] activePlan(SharedPreferences db,LocalDate date,int m){String saved=db.getString("plan_"+date+":"+m,db.getString("plan_"+m,null));return saved==null?plans[m]:saved.isEmpty()?new String[0]:saved.split("\\n");}
}
