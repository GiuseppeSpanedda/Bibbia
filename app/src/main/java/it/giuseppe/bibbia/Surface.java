package it.giuseppe.bibbia;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.function.*;

abstract class Surface extends Activity {
    static final int ALL=-1, WRAP=-2, MID=Gravity.CENTER;
    SharedPreferences prefs;
    int bg, ink, green, muted, line, soft, gold, mode;
    float density;
    static final Typeface SERIF=Typeface.SERIF, BOLD=Typeface.create("sans-serif-medium",0);
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("studio",MODE_PRIVATE);
        density=getResources().getDisplayMetrics().density;
        mode=prefs.getInt("mode",0);
        int[] palette=new int[][]{
            {0xffFFFCF5,0xff292D26,0xff185747,0xff62685E,0xffE8E3D7,0xffE4EEE5,0xff956626},
            {0xffF5E9CE,0xff382E22,0xff59451E,0xff67583E,0xffDCCAA7,0xffE9DAB7,0xff84531C},
            {0xff151F20,0xffF5EFDD,0xff9FD9BF,0xffB2BFB7,0xff344243,0xff28413D,0xffE7C081}
        }[mode];
        bg=palette[0];ink=palette[1];green=palette[2];muted=palette[3];line=palette[4];soft=palette[5];gold=palette[6];
        getWindow().setBackgroundDrawable(new ColorDrawable(bg));
    }
    void insets(Window w, View root) {
        w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
        if(Build.VERSION.SDK_INT>=30){
            w.setDecorFitsSystemWindows(false);
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            w.getInsetsController().setSystemBarsAppearance(mode==2?0:flags,flags);
            root.setOnApplyWindowInsetsListener((v,i)->{
                int types=WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout();
                if(w!=getWindow())types|=WindowInsets.Type.ime();
                Insets s=i.getInsets(types);
                v.setPadding(s.left,s.top,s.right,s.bottom);return i;
            });
        }else if(mode!=2){
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }
    int dp(float v){return Math.round(v*density);}
    LinearLayout box(boolean vertical){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        l.setGravity(vertical?Gravity.CENTER_HORIZONTAL:Gravity.CENTER_VERTICAL);return l;
    }
    void add(LinearLayout l,View child,int w,int h,float weight){
        l.addView(child,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight));
    }
    void put(LinearLayout l,View child){add(l,child,ALL,WRAP,0);}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void space(LinearLayout l,int n){add(l,new View(this),n,n,0);}
    void rule(LinearLayout l){View v=new View(this);v.setBackgroundColor(line);l.addView(v,ALL,1);}
    TextView txt(String s,float size,int color,Typeface font){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(font);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);return t;
    }
    void one(TextView t){t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);}
    TextView center(String s,float size,int color,Typeface font){
        TextView t=txt(s,size,color,font);t.setGravity(MID);return t;
    }
    TextView caps(String s){
        TextView t=center(s.toUpperCase(java.util.Locale.ITALIAN),11,gold,BOLD);
        t.setLetterSpacing(.17f);return t;
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    Drawable icon(int id,int color,int size){
        Drawable d=getDrawable(id).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;
    }
    void action(View v,Runnable r){
        Drawable back=v.getBackground();
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x356A9274),back,shape(Color.WHITE,12)));
        v.setOnClickListener(o->r.run());v.setFocusable(true);
    }
    ImageView button(int id,String name,int color,Runnable r){
        ImageView v=new ImageView(this);v.setImageDrawable(icon(id,color,24));v.setContentDescription(name);
        v.setScaleType(ImageView.ScaleType.CENTER);action(v,r);return v;
    }
    TextView chip(String s,boolean active,Runnable r){
        TextView t=center(s,15,active?bg:green,BOLD);
        t.setBackground(shape(active?green:soft,14));t.setMinHeight(dp(48));pad(t,5,8);action(t,r);return t;
    }
    TextView option(int id,String s,Runnable r){
        TextView t=txt(s,17,ink,Typeface.DEFAULT);
        t.setCompoundDrawables(icon(id,green,22),null,null,null);t.setCompoundDrawablePadding(dp(16));
        pad(t,22,15);t.setMinHeight(dp(54));action(t,r);return t;
    }
    ListView list(){
        ListView v=new ListView(this);v.setDivider(null);v.setCacheColorHint(Color.TRANSPARENT);v.setVerticalScrollBarEnabled(false);
        v.setSelector(new ColorDrawable(0x225C9273));return v;
    }
    abstract class Rows extends BaseAdapter {
        public Object getItem(int i){return i;}
        public long getItemId(int i){return i;}
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    class Panel extends Dialog {
        LinearLayout root=box(true);
        Panel(String name){
            super(Surface.this,android.R.style.Theme_Material_Light_NoActionBar);
            Window w=getWindow();
            w.setBackgroundDrawable(new ColorDrawable(bg));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            root.setBackgroundColor(bg);
            LinearLayout bar=box(false);pad(bar,10,7);
            TextView title=txt(name,24,ink,SERIF);one(title);pad(title,10,6);
            add(bar,title,0,WRAP,1);
            add(bar,button(R.drawable.ic_close,"Chiudi",green,this::dismiss),48,48,0);
            put(root,bar);rule(root);setContentView(root);insets(w,root);
        }
        LinearLayout content(){
            ScrollView scroll=new ScrollView(Surface.this);
            LinearLayout inner=box(true);scroll.addView(inner);add(root,scroll,ALL,0,1);return inner;
        }
    }
    EditText input(String hint){
        EditText e=new EditText(this);e.setHint(hint);e.setHintTextColor(muted);e.setTextColor(ink);
        e.setTextSize(17);e.setBackground(shape(soft,16));pad(e,16,14);e.setMinHeight(dp(52));return e;
    }
    void observe(EditText e,Consumer<String> onChange){
        e.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){onChange.accept(s.toString());}
        });
    }
}
