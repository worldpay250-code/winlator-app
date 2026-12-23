package com.winlator;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.util.*;
import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.core.AppUtils;

public class DesktopActivity extends Activity {
    DesktopView desktop;
    LinearLayout root, taskbar;
    static final int PICK_ANDROID=40;
    
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(4,15,32));
        getWindow().setNavigationBarColor(Color.rgb(5,10,18));
        getWindow().getDecorView().setSystemUiVisibility(0);
        build();
    }
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    TextView txt(String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);return t;
    }
    void build(){
        root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.BLACK);
        desktop=new DesktopView(this);
        root.addView(desktop,new LinearLayout.LayoutParams(-1,0,1));
        taskbar=new LinearLayout(this);taskbar.setGravity(Gravity.CENTER_VERTICAL);
        taskbar.setPadding(dp(7),dp(3),dp(7),dp(3));taskbar.setBackgroundColor(0xee101722);
        Button start=taskButton("IG",22);taskbar.addView(start,new LinearLayout.LayoutParams(dp(48),dp(44)));
        start.setOnClickListener(v->showStartMenu());
        TextView search=txt("⌕  Search apps",13);search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(8),0,0,0);search.setBackgroundColor(0xff303b4b);
        taskbar.addView(search,new LinearLayout.LayoutParams(0,dp(38),1));
        search.setOnClickListener(v->showStartMenu());
        Button explorer=taskButton("📁",18);taskbar.addView(explorer);explorer.setOnClickListener(v->openItem("This PC"));
        Button browser=taskButton("🌐",18);taskbar.addView(browser);browser.setOnClickListener(v->openItem("About"));
        Button apps=taskButton("▦",18);taskbar.addView(apps);apps.setOnClickListener(v->showStartMenu());
        TextView clock=txt("4G  ▴  🔋\n"+new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new Date()),10);
        clock.setGravity(Gravity.CENTER);clock.setPadding(dp(5),0,dp(4),0);taskbar.addView(clock,new LinearLayout.LayoutParams(dp(68),dp(44)));
        root.addView(taskbar,new LinearLayout.LayoutParams(-1,dp(49)));
        setContentView(root);
    }
    Button taskButton(String s,int size){
        Button b=new Button(this);b.setText(s);b.setTextSize(size);b.setTextColor(Color.WHITE);b.setAllCaps(false);
        b.setPadding(0,0,0,0);b.setBackgroundColor(Color.TRANSPARENT);return b;
    }
    void showStartMenu(){
        final String[] opts={"This PC","Install EXE / MSI","My Programs","Containers","Settings","Android APK","About"};
        new AlertDialog.Builder(this).setTitle("Start").setItems(opts,(d,w)->openItem(opts[w])).show();
    }
    void openItem(String name){
        if(name.equals("This PC")||name.equals("Install EXE / MSI")||name.equals("PC EXE")||name.equals("Downloads")){openFiles();return;}
        if(name.equals("My Programs")){openWindows(R.id.menu_item_shortcuts);return;}
        if(name.equals("Containers")){openWindows(R.id.menu_item_containers);return;}
        if(name.equals("Settings")){openWindows(R.id.menu_item_settings);return;}
        if(name.equals("Android APK")){pick();return;}
        new AlertDialog.Builder(this).setTitle("About").setMessage("Desktop.\nPowered by Winlator by brunodev85 (LGPL-2.1), with Wine and Box64.\nNot affiliated with Microsoft.").setPositiveButton("OK",null).show();
    }
    void openWindows(int menuItemId){
        Intent i=new Intent(this,MainActivity.class);i.putExtra("selected_menu_item_id",menuItemId);startActivity(i);
    }
    void openFiles(){
        ArrayList<Container> list=new ContainerManager(this).getContainers();
        if(list.isEmpty()){
            Toast.makeText(this,"Create a container first (+), then come back",Toast.LENGTH_LONG).show();
            openWindows(R.id.menu_item_containers);return;
        }
        Intent i=new Intent(this,MainActivity.class);
        i.putExtra("container_id",list.get(0).id);i.putExtra("start_path",AppUtils.DIRECTORY_DOWNLOADS);
        startActivity(i);
    }
    void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/vnd.android.package-archive");i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_ANDROID);
    }
    @Override protected void onActivityResult(int r,int result,Intent data){
        super.onActivityResult(r,result,data);
        if(r!=PICK_ANDROID||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(data.getData(),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}
        catch(Exception e){Toast.makeText(this,"Could not open installer",Toast.LENGTH_LONG).show();}
    }

    class DesktopView extends View {
        Paint p=new Paint(3); String[] labels={"User Files","Browser","User Guide","Downloads","Media Player","This PC","Camera","Recycle Bin","Android APK","PC EXE","My Programs","Settings"};
        String[] icons={"👤","🌐","📘","⬇","▶","🖥","📷","🗑","🤖","💻","🧩","⚙"};
        int cols=4; float cellW,cellH; int selected=-1;
        DesktopView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void text(Canvas c,String s,float x,float y,int size,int color){
            p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();
            // Windows-inspired blue desktop wallpaper
            p.setShader(new LinearGradient(0,0,w,h, new int[]{0xff03152f,0xff0756a5,0xff001a43},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p);p.setShader(null);
            // bright window panes on right, similar to Windows 10 wallpaper
            float x=w*.69f,y=h*.48f,ww=w*.25f,hh=h*.18f;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setColor(0xff72d9ff);
            p.setShadowLayer(dp(18),0,0,0xff159fff);
            c.drawRect(x,y,x+ww,y+hh,p);c.drawRect(x+ww+dp(5),y,x+ww*2+dp(5),y+hh,p);
            c.drawRect(x,y+hh+dp(5),x+ww,y+hh*2+dp(5),p);c.drawRect(x+ww+dp(5),y+hh+dp(5),x+ww*2+dp(5),y+hh*2+dp(5),p);
            p.clearShadowLayer();p.setStyle(Paint.Style.FILL);
            cellW=w/4f;cellH=Math.max(dp(91),h/6.5f);
            for(int i=0;i<labels.length;i++){
                int col=i%cols,row=i/cols;float cx=cellW*(col+.5f),top=dp(12)+row*cellH;
                if(selected==i){p.setColor(0x554caaff);c.drawRoundRect(cx-cellW*.43f,top,cx+cellW*.43f,top+cellH-dp(4),dp(5),dp(5),p);}
                text(c,icons[i],cx,top+dp(34),dp(29),Color.WHITE);
                String lab=labels[i]; if(lab.length()>13)lab=lab.substring(0,12);
                text(c,lab,cx,top+dp(53),dp(10),Color.WHITE);
            }
            // subtle desktop hint
            p.setTextAlign(Paint.Align.LEFT);p.setTextSize(dp(10));p.setColor(0xaaffffff);
            c.drawText("Powered by Winlator",dp(10),h-dp(10),p);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_UP){
                float cellH=Math.max(dp(91),getHeight()/6.5f);
                int col=Math.min(3,(int)(e.getX()/(getWidth()/4f)));
                int row=(int)((e.getY()-dp(12))/cellH);
                int index=row*4+col;
                if(row>=0&&index>=0&&index<labels.length){selected=index;invalidate();openItem(labels[index]);}
                return true;
            }return true;
        }
    }
}
