package com.takhlees.app;

import android.app.*;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    DB db;
    LinearLayout root, body, bar;
    int blue = 0xff155eef, dark = 0xff182230, pale = 0xfff2f4f7;
    String currency = "YER";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xff123b75);
        db = new DB();
        showHome();
    }

    class DB extends SQLiteOpenHelper {
        DB() { super(MainActivity.this, "takhlees.db", null, 1); }
        public void onCreate(SQLiteDatabase d) {
            d.execSQL("CREATE TABLE clients(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT)");
            d.execSQL("CREATE TABLE shipments(id INTEGER PRIMARY KEY AUTOINCREMENT,code TEXT,client TEXT,date TEXT,customs TEXT,plate TEXT,port TEXT,custom_fee REAL,tax_fee REAL,other_fee REAL,service_fee REAL,status TEXT)");
            d.execSQL("CREATE TABLE transactions(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT,client TEXT,shipment TEXT,amount REAL,currency TEXT,date TEXT,note TEXT)");
        }
        public void onUpgrade(SQLiteDatabase d,int o,int n) {}
    }

    String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(12,10,12,10); t.setGravity(Gravity.RIGHT); t.setTextDirection(View.TEXT_DIRECTION_RTL); return t;
    }
    Button button(String s, Runnable r) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false);
        b.setOnClickListener(v -> r.run()); return b;
    }
    void base(String title) {
        root = new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(pale);
        TextView head = text("تخليص  |  " + title, 21, -1); head.setTypeface(null, Typeface.BOLD);
        head.setBackgroundColor(0xff123b75); root.addView(head);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        bar = new LinearLayout(this); bar.setOrientation(0); bar.setPadding(4,4,4,4);
        String[][] tabs={{"الرئيسية","home"},{"العملاء","clients"},{"الشحنات","shipments"},{"القبض والصرف","money"},{"التقارير","reports"}};
        for(String[] x:tabs) bar.addView(button(x[0],()->navigate(x[1])));
        hsv.addView(bar); root.addView(hsv);
        ScrollView sc = new ScrollView(this); body = new LinearLayout(this); body.setPadding(12,8,12,20); body.setOrientation(1);
        sc.addView(body); root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }
    void navigate(String s) {
        if(s.equals("home")) showHome(); else if(s.equals("clients")) showClients();
        else if(s.equals("shipments")) showShipments(); else if(s.equals("money")) showMoney(); else showReports();
    }
    void section(String s) { TextView t=text(s,18,dark); t.setTypeface(null,Typeface.BOLD); body.addView(t); }
    EditText field(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setSingleLine(true); e.setTextDirection(View.TEXT_DIRECTION_RTL);
        e.setPadding(14,8,14,8); e.setBackgroundColor(-1); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,5,0,5); body.addView(e,p); return e;
    }
    void line(String s) { body.addView(text(s,15,dark)); }
    String val(EditText e) { return e.getText().toString().trim(); }
    void showHome() {
        base("الرئيسية"); section("مرحباً بك في نظام التخليص الجمركي");
        line("إدارة العملاء والشحنات والعمليات المالية من هاتفك.");
        body.addView(button("إضافة عميل جديد",()->clientForm()));
        body.addView(button("إضافة شحنة جديدة",()->shipmentForm()));
        body.addView(button("تسجيل قبض",()->transactionForm("قبض")));
        body.addView(button("تسجيل صرف",()->transactionForm("صرف")));
        showBalances();
    }
    void showClients() {
        base("العملاء"); section("العملاء المسجلون"); body.addView(button("+ إضافة عميل",()->clientForm()));
        Cursor c=db.getReadableDatabase().rawQuery("SELECT id,name,phone FROM clients ORDER BY id DESC",null);
        while(c.moveToNext()) line(c.getInt(0)+" - "+c.getString(1)+(c.getString(2)==null||c.getString(2).isEmpty()?"":" | "+c.getString(2)));
        c.close();
    }
    void clientForm() {
        base("إضافة عميل"); section("بيانات العميل"); EditText name=field("اسم العميل (إلزامي)"); EditText phone=field("رقم الهاتف");
        body.addView(button("حفظ العميل",()->{
            if(val(name).isEmpty()){toast("يرجى إدخال اسم العميل");return;}
            ContentValues v=new ContentValues();v.put("name",val(name));v.put("phone",val(phone));
            db.getWritableDatabase().insert("clients",null,v);toast("تم حفظ العميل");showClients();
        }));
    }
    String[] clients() {
        Cursor c=db.getReadableDatabase().rawQuery("SELECT name FROM clients ORDER BY name",null);
        String[] a=new String[c.getCount()+1];a[0]="";int i=1;while(c.moveToNext())a[i++]=c.getString(0);c.close();return a;
    }
    void shipmentForm() {
        base("إضافة شحنة"); section("بيانات الشحنة");
        EditText client=field("اسم العميل"); EditText customs=field("رقم البيان الجمركي");
        EditText plate=field("رقم لوحة سيارة النقل (اختياري)"); EditText port=field("اسم المنفذ الجمركي");
        EditText cf=field("الرسوم الجمركية"); EditText tf=field("رسوم الرقم الضريبي");
        EditText of=field("المصاريف الأخرى"); EditText sf=field("أتعاب التخليص");
        Spinner st=new Spinner(this); String[] statuses={"جديدة","قيد التخليص","مكتملة","متوقفة"}; st.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,statuses)); body.addView(st);
        line("تاريخ الشحنة: "+today()+" (يُحفظ تلقائياً)");
        body.addView(button("حفظ الشحنة",()->{
            if(val(client).isEmpty()||val(customs).isEmpty()){toast("أدخل اسم العميل ورقم البيان الجمركي");return;}
            SQLiteDatabase d=db.getWritableDatabase(); Cursor c=d.rawQuery("SELECT COUNT(*) FROM shipments",null);c.moveToFirst();int n=c.getInt(0)+1;c.close();
            ContentValues v=new ContentValues();v.put("code",String.format(Locale.US,"SH-%04d",n));v.put("client",val(client));v.put("date",today());
            v.put("customs",val(customs));v.put("plate",val(plate));v.put("port",val(port));v.put("custom_fee",num(cf));v.put("tax_fee",num(tf));v.put("other_fee",num(of));v.put("service_fee",num(sf));v.put("status",st.getSelectedItem().toString());
            d.insert("shipments",null,v);toast("تم حفظ الشحنة");showShipments();
        }));
    }
    double num(EditText e){try{return Double.parseDouble(val(e));}catch(Exception ex){return 0;}}
    void showShipments() {
        base("الشحنات"); section("الشحنات المسجلة"); body.addView(button("+ إضافة شحنة",()->shipmentForm()));
        Cursor c=db.getReadableDatabase().rawQuery("SELECT code,client,date,customs,port,status FROM shipments ORDER BY id DESC",null);
        while(c.moveToNext()) line(c.getString(0)+" | "+c.getString(1)+"\nالتاريخ: "+c.getString(2)+" | البيان: "+c.getString(3)+"\nالمنفذ: "+c.getString(4)+" | الحالة: "+c.getString(5));
        c.close();
    }
    void transactionForm(String kind) {
        base("تسجيل "+kind); section("العملية المالية");
        EditText client=field("اسم العميل"); EditText shipment=field("رقم الشحنة (اختياري)");
        EditText amount=field("المبلغ"); Spinner cur=new Spinner(this);
        cur.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"YER","USD","SAR"}));body.addView(cur);
        EditText note=field("البيان / ملاحظات");
        body.addView(button("حفظ العملية",()->{
            if(num(amount)<=0){toast("أدخل مبلغاً صحيحاً");return;}
            ContentValues v=new ContentValues();v.put("kind",kind);v.put("client",val(client));v.put("shipment",val(shipment));v.put("amount",num(amount));v.put("currency",cur.getSelectedItem().toString());v.put("date",today());v.put("note",val(note));
            db.getWritableDatabase().insert("transactions",null,v);toast("تم تسجيل "+kind);showMoney();
        }));
    }
    void showMoney() {
        base("القبض والصرف"); section("تسجيل العمليات");
        body.addView(button("+ تسجيل قبض",()->transactionForm("قبض")));
        body.addView(button("+ تسجيل صرف",()->transactionForm("صرف")));
        Cursor c=db.getReadableDatabase().rawQuery("SELECT kind,client,shipment,amount,currency,date,note FROM transactions ORDER BY id DESC",null);
        while(c.moveToNext()) line(c.getString(0)+" | "+c.getString(1)+" | "+c.getDouble(3)+" "+c.getString(4)+"\nالشحنة: "+c.getString(2)+" | "+c.getString(5)+"\n"+c.getString(6));
        c.close();
    }
    void showBalances() {
        section("ملخص الأرصدة");
        for(String cur:new String[]{"YER","USD","SAR"}) {
            double in=total("قبض",cur),out=total("صرف",cur);
            line(cur+"  |  المقبوض: "+in+"  |  المصروف: "+out+"  |  الرصيد: "+(in-out));
        }
    }
    double total(String kind,String cur) {
        Cursor c=db.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind=? AND currency=?",new String[]{kind,cur});
        c.moveToFirst();double x=c.getDouble(0);c.close();return x;
    }
    void showReports() {
        base("التقارير"); section("ملخص مالي حسب العملة"); showBalances();
        section("عدد السجلات");
        line("العملاء: "+count("clients")+" | الشحنات: "+count("shipments")+" | العمليات: "+count("transactions"));
    }
    int count(String table){Cursor c=db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM "+table,null);c.moveToFirst();int n=c.getInt(0);c.close();return n;}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}
