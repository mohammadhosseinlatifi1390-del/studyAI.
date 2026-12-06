package com.studyai.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREF="study_ai_data", LOG="logs";
    private TextView status,total,history,voiceText;
    private EditText taskInput;
    private SpeechRecognizer speech;
    private String activeTask="";
    private long startedAt=0;
    private final SimpleDateFormat clock=new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFmt=new SimpleDateFormat("yyyy/MM/dd", new Locale("fa"));

    @Override public void onCreate(Bundle b) { super.onCreate(b); getWindow().setStatusBarColor(0xFFF7F8FC); getWindow().setNavigationBarColor(0xFFF7F8FC); getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); loadActive(); buildUi(); requestNeededPermissions(); refresh(); }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int size,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.RIGHT); t.setTextDirection(View.TEXT_DIRECTION_RTL); return t; }
    private void buildUi(){
        ScrollView scroll=new ScrollView(this); LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(20),dp(22),dp(20),dp(28)); root.setBackgroundColor(0xFFF7F8FC); scroll.addView(root); setContentView(scroll);
        TextView head=text("Study AI",28,0xFF172554); head.setGravity(Gravity.CENTER); head.setTypeface(null,1); root.addView(head);
        TextView sub=text("دستیار صوتی مدیریت مطالعه",14,0xFF64748B); sub.setGravity(Gravity.CENTER); root.addView(sub,params(WRAP,dp(34)));
        LinearLayout card=card(root); status=text("هنوز فعالیتی شروع نشده",18,0xFF0F172A); status.setGravity(Gravity.CENTER); card.addView(status,params(MATCH,dp(55)));
        total=text("مجموع مطالعه امروز: ۰ دقیقه",16,0xFF1D4ED8); total.setGravity(Gravity.CENTER); card.addView(total,params(MATCH,dp(40)));
        Button mic=button("🎙️  فرمان صوتی",0xFF2563EB); card.addView(mic,params(MATCH,dp(54))); mic.setOnClickListener(v->listen());
        voiceText=text("برای شروع بگو: شروع مطالعه ریاضی",13,0xFF64748B); voiceText.setGravity(Gravity.CENTER); card.addView(voiceText,params(MATCH,dp(42)));
        TextView label=text("ثبت دستی فعالیت",17,0xFF0F172A); label.setTypeface(null,1); root.addView(label,params(MATCH,dp(42)));
        taskInput=new EditText(this); taskInput.setSingleLine(true); taskInput.setHint("مثلاً ریاضی یا آزمون هوش"); taskInput.setTextDirection(View.TEXT_DIRECTION_RTL); taskInput.setPadding(dp(14),0,dp(14),0); taskInput.setBackgroundColor(0xFFFFFFFF); root.addView(taskInput,params(MATCH,dp(52)));
        Button start=button("شروع فعالیت",0xFF0F766E); root.addView(start,params(MATCH,dp(48))); start.setOnClickListener(v->{String s=taskInput.getText().toString().trim(); if(!s.isEmpty()) startTask(s);});
        Button stop=button("پایان فعالیت",0xFF475569); root.addView(stop,params(MATCH,dp(48))); stop.setOnClickListener(v->stopTask());
        TextView rem=text("یادآوری",17,0xFF0F172A); rem.setTypeface(null,1); root.addView(rem,params(MATCH,dp(48)));
        Button reminder=button("＋ تنظیم یادآور",0xFF7C3AED); root.addView(reminder,params(MATCH,dp(48))); reminder.setOnClickListener(v->reminderDialog());
        TextView hist=text("سوابق امروز",17,0xFF0F172A); hist.setTypeface(null,1); root.addView(hist,params(MATCH,dp(48)));
        history=text("هنوز فعالیتی ثبت نشده است",14,0xFF334155); LinearLayout hcard=card(root); hcard.addView(history,params(MATCH,WRAP));
        TextView hint=text("فرمان‌ها: «شروع مطالعه علوم» • «پایان مطالعه» • «یادآوری کن ساعت ۱۸:۳۰ آزمون هوش»",12,0xFF64748B); hint.setPadding(0,dp(18),0,0); root.addView(hint,params(MATCH,WRAP));
    }
    private static final int MATCH=-1, WRAP=-2;
    private LinearLayout.LayoutParams params(int w,int h){return new LinearLayout.LayoutParams(w,h);} 
    private LinearLayout card(LinearLayout parent){ LinearLayout c=new LinearLayout(this); c.setOrientation(1); c.setPadding(dp(16),dp(14),dp(16),dp(14)); c.setBackground(roundBg(0xFFFFFFFF)); LinearLayout.LayoutParams p=params(MATCH,WRAP); p.setMargins(0,dp(14),0,dp(12)); parent.addView(c,p); return c; }
    private android.graphics.drawable.Drawable roundBg(int color){ android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(18)); d.setStroke(dp(1),0xFFE2E8F0); return d; }
    private Button button(String s,int color){Button b=new Button(this); b.setText(s); b.setTextSize(15); b.setTextColor(-1); b.setAllCaps(false); b.setBackground(roundBg(color)); return b;}
    private void requestNeededPermissions(){ if(Build.VERSION.SDK_INT>=23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10); if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},11); }
    private void listen(){
        if(!SpeechRecognizer.isRecognitionAvailable(this)){voiceText.setText("سرویس تشخیص گفتار روی گوشی فعال نیست؛ سرویس گفتار گوگل را نصب یا فعال کن."); return;}
        try { if(speech!=null) speech.destroy(); speech=SpeechRecognizer.createSpeechRecognizer(this); speech.setRecognitionListener(new RecognitionListener(){ public void onReadyForSpeech(Bundle p){voiceText.setText("گوش می‌دهم...");} public void onBeginningOfSpeech(){} public void onRmsChanged(float r){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){voiceText.setText("در حال تشخیص گفتار...");} public void onError(int e){voiceText.setText("صدا تشخیص داده نشد. دوباره تلاش کن.");} public void onResults(Bundle b){ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); if(r!=null&&!r.isEmpty()){String s=r.get(0); voiceText.setText("شنیدم: "+s); handleCommand(s);}} public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle p){} }); Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH); i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR"); i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"fa-IR"); i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3); speech.startListening(i); } catch(Exception e){voiceText.setText("امکان شروع تشخیص گفتار وجود ندارد.");}
    }
    private void handleCommand(String raw){String s=raw.replace('ي','ی').replace('ك','ک').trim(); String low=s.toLowerCase(new Locale("fa"));
        if(low.contains("یادآوری")||low.contains("یاد اوری")||low.contains("یادآور")){ parseReminder(s); return; }
        if(low.contains("پایان")||low.contains("تموم")||low.contains("تمام")||low.contains("توقف")){stopTask();return;}
        if(low.contains("شروع")||low.contains("آغاز")){String name=s.replaceAll("(?i)شروع|آغاز|مطالعه|کار|فعالیت|رو", " ").trim(); if(name.isEmpty()) name="مطالعه"; startTask(name); return;}
        voiceText.setText("فرمان را متوجه نشدم. مثلاً بگو: شروع مطالعه ریاضی");
    }
    private void startTask(String name){if(startedAt>0){new AlertDialog.Builder(this).setMessage("یک فعالیت در حال اجراست. ابتدا آن را تمام کن.").setPositiveButton("باشه",null).show();return;} activeTask=name; startedAt=System.currentTimeMillis(); getPreferences(0).edit().putString("active",activeTask).putLong("started",startedAt).apply(); refresh(); voiceText.setText("شروع شد: "+name);}
    private void stopTask(){if(startedAt==0){voiceText.setText("فعالیتی در حال اجرا نیست.");return;} long end=System.currentTimeMillis(), duration=end-startedAt; try{JSONArray a=new JSONArray(getPreferences(0).getString(LOG,"[]")); JSONObject o=new JSONObject(); o.put("name",activeTask);o.put("start",startedAt);o.put("end",end);o.put("duration",duration);a.put(o);getPreferences(0).edit().putString(LOG,a.toString()).remove("active").remove("started").apply();}catch(Exception ignored){} String done=activeTask;activeTask="";startedAt=0;refresh();voiceText.setText("پایان "+done+"؛ مدت: "+formatDuration(duration));}
    private void loadActive(){activeTask=getPreferences(0).getString("active","");startedAt=getPreferences(0).getLong("started",0);}
    private String formatDuration(long ms){long m=ms/60000; long h=m/60; m%=60; return h>0?h+" ساعت و "+m+" دقیقه":m+" دقیقه";}
    private void refresh(){if(status==null)return; if(startedAt>0)status.setText("در حال انجام: "+activeTask+"\nشروع: "+clock.format(new Date(startedAt)));else status.setText("اکنون فعالیتی در حال اجرا نیست"); try{JSONArray a=new JSONArray(getPreferences(0).getString(LOG,"[]"));long sum=0;StringBuilder sb=new StringBuilder();String today=new SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date());for(int i=a.length()-1;i>=0;i--){JSONObject o=a.getJSONObject(i);long st=o.getLong("start");if(new SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(st)).equals(today)){sum+=o.getLong("duration");sb.append("• ").append(o.getString("name")).append("  ").append(clock.format(new Date(st))).append(" تا ").append(clock.format(new Date(o.getLong("end")))).append("  ( ").append(formatDuration(o.getLong("duration"))).append(" )\n");}}if(startedAt>0 && new SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(startedAt)).equals(today))sum+=System.currentTimeMillis()-startedAt;total.setText("مجموع مطالعه امروز: "+formatDuration(sum));history.setText(sb.length()==0?"هنوز فعالیتی ثبت نشده است":sb.toString());}catch(Exception e){history.setText("سوابق قابل خواندن نیست.");}}
    private void reminderDialog(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(12),dp(8),dp(12),0);EditText title=new EditText(this);title.setHint("عنوان یادآوری");title.setTextDirection(View.TEXT_DIRECTION_RTL);box.addView(title);EditText time=new EditText(this);time.setHint("ساعت به شکل 18:30");time.setInputType( android.text.InputType.TYPE_CLASS_DATETIME | android.text.InputType.TYPE_DATETIME_VARIATION_TIME);box.addView(time);new AlertDialog.Builder(this).setTitle("تنظیم یادآور امروز").setView(box).setNegativeButton("لغو",null).setPositiveButton("ثبت",(d,w)->scheduleReminder(title.getText().toString(),time.getText().toString())).show();}
    private void parseReminder(String s){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d{1,2})[:٫.](\\d{2})").matcher(s);if(!m.find()){reminderDialog();return;}String title=s.replace(m.group(),"").replace("یادآوری کن","").replace("یادآوری","").trim();scheduleReminder(title,m.group(1)+":"+m.group(2));}
    private void scheduleReminder(String title,String time){try{String[] p=time.trim().split(":");int h=Integer.parseInt(p[0]),m=Integer.parseInt(p[1]);if(h>23||m>59)throw new Exception();Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,m);c.set(Calendar.SECOND,0);if(c.getTimeInMillis()<=System.currentTimeMillis())c.add(Calendar.DAY_OF_YEAR,1);Intent i=new Intent(this,ReminderReceiver.class);i.putExtra("title",title.isEmpty()?"زمان انجام کار رسیده است":title);PendingIntent pi=PendingIntent.getBroadcast(this,(int)(c.getTimeInMillis()/60000),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);voiceText.setText("یادآور برای "+clock.format(c.getTime())+" ثبت شد.");}catch(Exception e){voiceText.setText("ساعت را درست وارد کن؛ مثلاً 18:30");}}
    @Override protected void onResume(){super.onResume();refresh();}
    @Override protected void onDestroy(){if(speech!=null)speech.destroy();super.onDestroy();}
}
