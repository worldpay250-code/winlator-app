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
import com.winlator.xenvironment.RootFS;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.OpenableColumns;
import java.io.*;
import org.json.JSONObject;

public class DesktopActivity extends Activity {
    DesktopView desktop;
    LinearLayout root, taskbar;
    static final int PICK_ANDROID=40, PICK_EXE=41;
    Uri pending;
    
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(4,15,32));
        getWindow().setNavigationBarColor(Color.rgb(5,10,18));
        getWindow().getDecorView().setSystemUiVisibility(0);
        build();
        handle(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);handle(i);}
    void handle(Intent i){
        if(i!=null&&Intent.ACTION_VIEW.equals(i.getAction())&&i.getData()!=null){pending=i.getData();i.setAction(Intent.ACTION_MAIN);install();}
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
        Button start=taskButton("▦",22);taskbar.addView(start,new LinearLayout.LayoutParams(dp(48),dp(44)));
        start.setOnClickListener(v->showStartMenu());
        TextView search=txt("⌕  Search apps",13);search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(8),0,0,0);search.setBackgroundColor(0xff303b4b);
        taskbar.addView(search,new LinearLayout.LayoutParams(0,dp(38),1));
        search.setOnClickListener(v->showStartMenu());
        Button explorer=taskButton("📁",18);taskbar.addView(explorer);explorer.setOnClickListener(v->openItem("This PC"));
        Button browser=taskButton("🌐",18);taskbar.addView(browser);browser.setOnClickListener(v->openItem("About"));
        Button apps=taskButton("☰",18);taskbar.addView(apps);apps.setOnClickListener(v->showStartMenu());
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
        if(name.equals("This PC")||name.equals("Downloads")){openFiles();return;}
        if(name.equals("Install EXE / MSI")||name.equals("PC EXE")){
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i,PICK_EXE);return;
        }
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
        if(r==PICK_EXE){if(result==RESULT_OK&&data!=null&&data.getData()!=null){pending=data.getData();install();}return;}
        if(r!=PICK_ANDROID||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(data.getData(),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}
        catch(Exception e){Toast.makeText(this,"Could not open installer",Toast.LENGTH_LONG).show();}
    }

    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void install(){
        if(pending==null)return;
        if(!RootFS.find(this).isValid()){
            toast("First time setup. When it finishes, come back and choose the file again.");
            pending=null;openWindows(R.id.menu_item_containers);return;
        }
        if(checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE,android.Manifest.permission.READ_EXTERNAL_STORAGE},1);return;
        }
        final Uri uri=pending;pending=null;
        String found=uri.getLastPathSegment();
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst())found=c.getString(0);
        }catch(Exception e){}
        if(found==null){toast("Could not read the file name");return;}
        final String name=new File(found).getName();
        String low=name.toLowerCase(Locale.ROOT);
        if(!low.endsWith(".exe")&&!low.endsWith(".msi")){toast("Choose an .exe or .msi file");return;}
        final ProgressDialog wait=ProgressDialog.show(this,"Installing",name,true,false);
        new Thread(()->{
            File dir=new File(AppUtils.DIRECTORY_DOWNLOADS,"Desktop");dir.mkdirs();
            File out=new File(dir,name);
            boolean ok=true;
            try{
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    File tmp=new File(dir,name+".part");
                    try(OutputStream o=new FileOutputStream(tmp)){
                        byte[] buf=new byte[65536];int n;
                        while((n=in.read(buf))>0)o.write(buf,0,n);
                    }
                    ok=tmp.renameTo(out);
                }
            }catch(Exception e){ok=false;}
            final boolean copied=ok;
            runOnUiThread(()->{
                if(!copied){wait.dismiss();toast("Could not copy the file. Check free storage.");return;}
                ContainerManager manager=new ContainerManager(this);
                if(!manager.getContainers().isEmpty()){wait.dismiss();run(manager.getContainers().get(0),out);return;}
                try{
                    JSONObject data=new JSONObject();data.put("name","Desktop");
                    manager.createContainerAsync(data,c->{
                        wait.dismiss();
                        if(c==null)toast("Setup failed. Check free storage.");else run(c,out);
                    });
                }catch(Exception e){wait.dismiss();toast("Setup failed");}
            });
        }).start();
    }
    void run(Container c,File file){
        Intent i=new Intent(this,XServerDisplayActivity.class);
        i.putExtra("container_id",c.id);i.putExtra("exec_path",file.getPath());
        startActivity(i);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)install();else{pending=null;toast("Storage permission is needed");}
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
            // blue desktop wallpaper
            p.setShader(new LinearGradient(0,0,w,h, new int[]{0xff03152f,0xff0756a5,0xff001a43},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p);p.setShader(null);
            // soft light circles
            p.setColor(0x2272d9ff);c.drawCircle(w*.85f,h*.62f,w*.38f,p);c.drawCircle(w*.70f,h*.72f,w*.22f,p);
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
            c.drawText("",dp(10),h-dp(10),p);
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
