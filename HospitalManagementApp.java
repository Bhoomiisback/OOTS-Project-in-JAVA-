// File: HospitalManagementApp.java
// A simple Swing "Hospital Management System" with login and core modules.
// Compile: javac HospitalManagementApp.java
// Run:     java HospitalManagementApp
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

class Patient {
    String id, name, gender, phone, address;
    int age;
    Patient(String id, String name, int age, String gender, String phone, String address){
        this.id=id; this.name=name; this.age=age; this.gender=gender; this.phone=phone; this.address=address;
    }
    @Override public String toString(){ return id+" - "+name+" ("+age+", "+gender+")"; }
}
class Doctor {
    String id, name, dept, phone;
    Doctor(String id, String name, String dept, String phone){ this.id=id; this.name=name; this.dept=dept; this.phone=phone; }
    @Override public String toString(){ return id+" - "+name+" ["+dept+"]"; }
}
class Appointment {
    String id, patientId, doctorId, datetime, note;
    Appointment(String id, String pid, String did, String datetime, String note){
        this.id=id; this.patientId=pid; this.doctorId=did; this.datetime=datetime; this.note=note;
    }
}
class Bill {
    String id, patientId;
    double amount;
    String items;
    LocalDateTime time;
    Bill(String id, String pid, double amount, String items, LocalDateTime time){
        this.id=id; this.patientId=pid; this.amount=amount; this.items=items; this.time=time;
    }
}

class PastelButton extends JButton {
    private final Color base, hover, text;
    public PastelButton(String label, Color base, Color hover, Color text){
        super(label);
        this.base=base; this.hover=hover; this.text=text;
        setOpaque(false); setForeground(text); setFocusPainted(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(8,16,8,16));
        setContentAreaFilled(false); setBackground(base);
        addMouseListener(new MouseAdapter(){
            @Override public void mouseEntered(MouseEvent e){ setBackground(hover); repaint(); }
            @Override public void mouseExited (MouseEvent e){ setBackground(base);  repaint(); }
        });
    }
    @Override protected void paintComponent(Graphics g){
        Graphics2D g2=(Graphics2D)g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0,0,0,20));
        g2.fillRoundRect(1,1,getWidth()-2,getHeight()-2,14,14);
        g2.setColor(getBackground());
        g2.fillRoundRect(2,2,getWidth()-4,getHeight()-4,14,14);
        super.paintComponent(g2);
        g2.dispose();
    }
    @Override public void updateUI(){ super.updateUI(); setContentAreaFilled(false); }
    @Override public boolean isOpaque(){ return false; }
}

public class HospitalManagementApp extends JFrame {
    // Pastel theme
    final Color BG      = Color.decode("#FFF7ED");   // peach cream
    final Color HEADER  = Color.decode("#FF6B6B");   // coral red
    final Color TEXT    = Color.decode("#3B3B3B");   // soft dark gray
    final Color CARD_BG = Color.decode("#F1F5F9");   // card/table bg
    final Color BTN     = Color.decode("#FDA4AF");   // soft rose
    final Color BTN_H   = Color.decode("#FB7185");   // darker rose
    final Color WHITE   = Color.WHITE;

    final Border SOFT_SHADOW = new CompoundBorder(
            new MatteBorder(1,1,2,1,new Color(0,0,0,35)),
            new EmptyBorder(8,8,10,8)
    );
    final Border ROUNDED_CARD = new CompoundBorder(
            new LineBorder(new Color(0,0,0,28), 1, true),
            new EmptyBorder(10,10,10,10)
    );

    // Data stores (in-memory)
    Map<String, Patient> patients = new LinkedHashMap<>();
    Map<String, Doctor>  doctors  = new LinkedHashMap<>();
    java.util.List<Appointment> appts = new ArrayList<>();
    java.util.List<Bill> bills = new ArrayList<>();
    DecimalFormat df = new DecimalFormat("#,##0.00");
    DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // UI models
    DefaultTableModel patientModel = new DefaultTableModel(new Object[]{"ID","Name","Age","Gender","Phone","Address"},0){
        public boolean isCellEditable(int r,int c){ return false; }
    };
    DefaultTableModel doctorModel  = new DefaultTableModel(new Object[]{"ID","Name","Dept","Phone"},0){
        public boolean isCellEditable(int r,int c){ return false; }
    };
    DefaultTableModel apptModel    = new DefaultTableModel(new Object[]{"ID","Patient","Doctor","DateTime","Note"},0){
        public boolean isCellEditable(int r,int c){ return false; }
    };
    DefaultTableModel billModel    = new DefaultTableModel(new Object[]{"ID","Patient","Amount","Items","Time"},0){
        public boolean isCellEditable(int r,int c){ return false; }
    };

    JComboBox<Patient> cbPatientForAppt = new JComboBox<>();
    JComboBox<Doctor>  cbDoctorForAppt  = new JComboBox<>();
    JComboBox<Patient> cbPatientForBill = new JComboBox<>();

    public HospitalManagementApp(){
        super("Hospital Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180,760); setLocationRelativeTo(null);
        setGlobalFont(new Font("Poppins", Font.PLAIN, 13));

        seedDemo();

        // Header
        JLabel title = new JLabel("Hospital Management System", SwingConstants.CENTER);
        title.setOpaque(true);
        title.setBackground(HEADER);
        title.setForeground(WHITE);
        title.setFont(new Font("Poppins", Font.BOLD, 20));
        title.setBorder(new EmptyBorder(12,14,12,14));
        add(title, BorderLayout.NORTH);

        getContentPane().setBackground(BG);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG);
        tabs.setBorder(new EmptyBorder(8,8,8,8));
        tabs.addTab("Patients",      buildPatientsPanel());
        tabs.addTab("Doctors",       buildDoctorsPanel());
        tabs.addTab("Appointments",  buildAppointmentsPanel());
        tabs.addTab("Billing",       buildBillingPanel());
        tabs.addTab("Reports",       buildReportsPanel());
        add(tabs, BorderLayout.CENTER);

        if(!loginDialog()) System.exit(0);

        refreshAllTables();
    }

    // Login
    boolean loginDialog(){
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(CARD_BG);
        p.setBorder(new LineBorder(new Color(0,0,0,28),1,true));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6,8,6,8);

        JLabel uL = new JLabel("Username:"); uL.setForeground(TEXT);
        JLabel pwL= new JLabel("Password:"); pwL.setForeground(TEXT);
        JTextField user = new JTextField(14);
        JPasswordField pass = new JPasswordField(14);

        gc.gridy=0; gc.gridx=0; gc.anchor=GridBagConstraints.EAST; p.add(uL,gc);
        gc.gridx=1; gc.fill=GridBagConstraints.HORIZONTAL; gc.weightx=1.0; p.add(user,gc);
        gc.gridy=1; gc.gridx=0; gc.fill=GridBagConstraints.NONE; gc.weightx=0; p.add(pwL,gc);
        gc.gridx=1; gc.fill=GridBagConstraints.HORIZONTAL; gc.weightx=1.0; p.add(pass,gc);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.setBackground(CARD_BG);
        PastelButton ok = new PastelButton("Login", BTN, BTN_H, WHITE);
        PastelButton cancel = new PastelButton("Cancel", BTN, BTN_H, WHITE);
        btns.add(ok); btns.add(cancel);

        JPanel wrap = new JPanel(new BorderLayout(10,10));
        wrap.setBackground(BG);
        wrap.setBorder(new EmptyBorder(10,12,10,12));
        wrap.add(p, BorderLayout.CENTER);
        wrap.add(btns, BorderLayout.SOUTH);

        JDialog d = new JDialog(this,"Login",true);
        d.setContentPane(wrap);
        d.pack(); d.setSize(new Dimension(Math.max(430,d.getWidth()), Math.max(200,d.getHeight())));
        d.setLocationRelativeTo(this);

        final boolean[] okPressed={false};
        ok.addActionListener(e->{
            String u=user.getText().trim();
            String pw=new String(pass.getPassword());
            if(u.equals("Dhruv") && pw.equals("java")){ okPressed[0]=true; d.dispose(); }
            else JOptionPane.showMessageDialog(d,"Invalid credentials. Use Dhruv / java.");
        });
        cancel.addActionListener(e-> d.dispose());
        d.setVisible(true);
        return okPressed[0];
    }

    // Patients panel
    JPanel buildPatientsPanel(){
        JPanel card = new JPanel(new BorderLayout(8,8));
        card.setBackground(BG);
        card.setBorder(new CompoundBorder(SOFT_SHADOW, ROUNDED_CARD));

        JTable table = new JTable(patientModel);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(new LineBorder(new Color(0,0,0,20),1,true));

        JPanel form = new JPanel(new GridLayout(2,6,8,8));
        form.setBackground(CARD_BG);
        JTextField id=new JTextField(), name=new JTextField(), age=new JTextField(),
                   gender=new JTextField(), phone=new JTextField(), addr=new JTextField();
        form.add(l("ID"));    form.add(id);
        form.add(l("Name"));  form.add(name);
        form.add(l("Age"));   form.add(age);
        form.add(l("Gender"));form.add(gender);
        form.add(l("Phone")); form.add(phone);
        form.add(l("Address"));form.add(addr);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setBackground(CARD_BG);
        PastelButton add = new PastelButton("Add", BTN, BTN_H, WHITE);
        PastelButton del = new PastelButton("Delete Selected", BTN, BTN_H, WHITE);
        actions.add(add); actions.add(del);

        add.addActionListener(e->{
            if(id.getText().isEmpty()||name.getText().isEmpty()) { msg("ID & Name required"); return; }
            int a=parseInt(age.getText()); if(a<0){ msg("Invalid age"); return; }
            Patient p=new Patient(id.getText().trim(), name.getText().trim(), a, gender.getText().trim(),
                                  phone.getText().trim(), addr.getText().trim());
            patients.put(p.id,p); cbPatientForAppt.addItem(p); cbPatientForBill.addItem(p);
            refreshPatientTable();
            msg("Patient added");
        });
        del.addActionListener(e->{
            int row=table.getSelectedRow(); if(row<0){ msg("Select a patient row"); return; }
            String pid=patientModel.getValueAt(row,0).toString();
            patients.remove(pid);
            cbPatientForAppt.removeAllItems(); cbPatientForBill.removeAllItems();
            for(Patient p2: patients.values()){ cbPatientForAppt.addItem(p2); cbPatientForBill.addItem(p2); }
            refreshPatientTable();
            msg("Patient removed");
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.add(form, BorderLayout.CENTER);
        south.add(actions, BorderLayout.SOUTH);

        card.add(sp, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // Doctors panel
    JPanel buildDoctorsPanel(){
        JPanel card = new JPanel(new BorderLayout(8,8));
        card.setBackground(BG);
        card.setBorder(new CompoundBorder(SOFT_SHADOW, ROUNDED_CARD));

        JTable table = new JTable(doctorModel);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(new LineBorder(new Color(0,0,0,20),1,true));

        JPanel form = new JPanel(new GridLayout(1,8,8,8));
        form.setBackground(CARD_BG);
        JTextField id=new JTextField(), name=new JTextField(), dept=new JTextField(), phone=new JTextField();
        form.add(l("ID")); form.add(id);
        form.add(l("Name")); form.add(name);
        form.add(l("Dept")); form.add(dept);
        form.add(l("Phone")); form.add(phone);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setBackground(CARD_BG);
        PastelButton add = new PastelButton("Add", BTN, BTN_H, WHITE);
        PastelButton del = new PastelButton("Delete Selected", BTN, BTN_H, WHITE);
        actions.add(add); actions.add(del);

        add.addActionListener(e->{
            if(id.getText().isEmpty()||name.getText().isEmpty()) { msg("ID & Name required"); return; }
            Doctor d=new Doctor(id.getText().trim(), name.getText().trim(), dept.getText().trim(), phone.getText().trim());
            doctors.put(d.id,d); cbDoctorForAppt.addItem(d);
            refreshDoctorTable();
            msg("Doctor added");
        });
        del.addActionListener(e->{
            int row=table.getSelectedRow(); if(row<0){ msg("Select a doctor row"); return; }
            String did=doctorModel.getValueAt(row,0).toString();
            doctors.remove(did);
            cbDoctorForAppt.removeAllItems();
            for(Doctor d2: doctors.values()) cbDoctorForAppt.addItem(d2);
            refreshDoctorTable();
            msg("Doctor removed");
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.add(form, BorderLayout.CENTER);
        south.add(actions, BorderLayout.SOUTH);

        card.add(sp, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // Appointments panel
    JPanel buildAppointmentsPanel(){
        JPanel card = new JPanel(new BorderLayout(8,8));
        card.setBackground(BG);
        card.setBorder(new CompoundBorder(SOFT_SHADOW, ROUNDED_CARD));

        JTable table = new JTable(apptModel);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(new LineBorder(new Color(0,0,0,20),1,true));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD_BG);
        form.setBorder(new EmptyBorder(8,8,8,8));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6,8,6,8);
        gc.anchor = GridBagConstraints.EAST;

        JTextField id = new JTextField(10);
        JTextField dt = new JTextField(16); // yyyy-MM-dd HH:mm
        JTextField note = new JTextField(18);

        addRow(form, gc, 0, "ID:", id);
        addRow(form, gc, 1, "Patient:", cbPatientForAppt);
        addRow(form, gc, 2, "Doctor:",  cbDoctorForAppt);
        addRow(form, gc, 3, "DateTime:", dt);
        addRow(form, gc, 4, "Note:",     note);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setBackground(CARD_BG);
        PastelButton add = new PastelButton("Create Appointment", BTN, BTN_H, WHITE);
        PastelButton del = new PastelButton("Delete Selected", BTN, BTN_H, WHITE);
        actions.add(add); actions.add(del);

        add.addActionListener(e->{
            if(id.getText().isEmpty()||cbPatientForAppt.getSelectedItem()==null||cbDoctorForAppt.getSelectedItem()==null||dt.getText().isEmpty()){
                msg("Fill ID, Patient, Doctor, DateTime"); return;
            }
            Patient p=(Patient)cbPatientForAppt.getSelectedItem();
            Doctor  d=(Doctor)cbDoctorForAppt.getSelectedItem();
            String when=dt.getText().trim();
            appts.add(0,new Appointment(id.getText().trim(), p.id, d.id, when, note.getText().trim()));
            refreshApptTable();
            msg("Appointment created");
        });
        del.addActionListener(e->{
            int row=table.getSelectedRow(); if(row<0){ msg("Select an appointment row"); return; }
            String aid=apptModel.getValueAt(row,0).toString();
            appts.removeIf(a->a.id.equals(aid));
            refreshApptTable();
            msg("Appointment removed");
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.add(form, BorderLayout.CENTER);
        south.add(actions, BorderLayout.SOUTH);

        card.add(sp, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // Billing panel
    JPanel buildBillingPanel(){
        JPanel card = new JPanel(new BorderLayout(8,8));
        card.setBackground(BG);
        card.setBorder(new CompoundBorder(SOFT_SHADOW, ROUNDED_CARD));

        JTable table = new JTable(billModel);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(new LineBorder(new Color(0,0,0,20),1,true));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD_BG);
        form.setBorder(new EmptyBorder(8,8,8,8));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6,8,6,8);
        gc.anchor = GridBagConstraints.EAST;

        JTextField id = new JTextField(10);
        JTextField amt = new JTextField(10);
        JTextField items = new JTextField(22);
        addRow(form, gc, 0, "Bill ID:", id);
        addRow(form, gc, 1, "Patient:", cbPatientForBill);
        addRow(form, gc, 2, "Amount (₹):", amt);
        addRow(form, gc, 3, "Items:", items);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setBackground(CARD_BG);
        PastelButton create = new PastelButton("Create Bill", BTN, BTN_H, WHITE);
        PastelButton delete = new PastelButton("Delete Selected", BTN, BTN_H, WHITE);
        PastelButton export = new PastelButton("Export Bills", BTN, BTN_H, WHITE);
        actions.add(create); actions.add(delete); actions.add(export);

        create.addActionListener(e->{
            if(id.getText().isEmpty()||cbPatientForBill.getSelectedItem()==null||amt.getText().isEmpty()){
                msg("Fill Bill ID, Patient, Amount"); return;
            }
            double a=parseDouble(amt.getText().trim()); if(a<=0){ msg("Invalid amount"); return; }
            Patient p=(Patient)cbPatientForBill.getSelectedItem();
            Bill b=new Bill(id.getText().trim(), p.id, a, items.getText().trim(), LocalDateTime.now());
            bills.add(0,b);
            refreshBillTable();
            msg("Bill created");
        });
        delete.addActionListener(e->{
            int row=table.getSelectedRow(); if(row<0){ msg("Select a bill row"); return; }
            String bid=billModel.getValueAt(row,0).toString();
            bills.removeIf(bb->bb.id.equals(bid));
            refreshBillTable();
            msg("Bill removed");
        });
        export.addActionListener(e-> exportBills());

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.add(form, BorderLayout.CENTER);
        south.add(actions, BorderLayout.SOUTH);

        card.add(sp, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // Reports panel
    JPanel buildReportsPanel(){
        JPanel card = new JPanel(new BorderLayout(8,8));
        card.setBackground(BG);
        card.setBorder(new CompoundBorder(SOFT_SHADOW, ROUNDED_CARD));

        JTextArea t = new JTextArea();
        t.setEditable(false);
        t.setBackground(CARD_BG);
        t.setForeground(TEXT);
        t.setBorder(new EmptyBorder(10,10,10,10));
        updateReportText(t);

        PastelButton refresh = new PastelButton("Refresh Report", BTN, BTN_H, WHITE);
        refresh.addActionListener(e-> updateReportText(t));

        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.setBackground(BG);
        south.add(refresh);

        card.add(new JScrollPane(t), BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // Utility builders
    JLabel l(String s){ JLabel x=new JLabel(s); x.setForeground(TEXT); return x; }
    void styleTable(JTable t){
        t.setBackground(WHITE);
        t.setForeground(TEXT);
        t.setRowHeight(22);
        t.setGridColor(new Color(0,0,0,25));
        t.getTableHeader().setReorderingAllowed(false);
    }
    void addRow(JPanel p, GridBagConstraints gc, int y, String label, JComponent comp){
        JLabel L=new JLabel(label); L.setForeground(TEXT);
        gc.gridy=y; gc.gridx=0; p.add(L,gc);
        gc.gridx=1; gc.fill=GridBagConstraints.HORIZONTAL; gc.weightx=1.0; p.add(comp,gc);
    }

    // Data operations
    void seedDemo(){
        Patient p1=new Patient("P1001","Aarav Verma",24,"M","98xxxxxxxx","Lucknow");
        Patient p2=new Patient("P1002","Sara Khan",31,"F","97xxxxxxxx","Kanpur");
        Patient p3=new Patient("P1003","Rohit Singh",42,"M","96xxxxxxxx","Noida");
        patients.put(p1.id,p1); patients.put(p2.id,p2); patients.put(p3.id,p3);

        Doctor d1=new Doctor("D2001","Dr. Mehta","Cardiology","90xxxxxxxx");
        Doctor d2=new Doctor("D2002","Dr. Roy","Neurology","90xxxxxxxx");
        Doctor d3=new Doctor("D2003","Dr. Iyer","Orthopedics","90xxxxxxxx");
        doctors.put(d1.id,d1); doctors.put(d2.id,d2); doctors.put(d3.id,d3);

        cbPatientForAppt.addItem(p1); cbPatientForAppt.addItem(p2); cbPatientForAppt.addItem(p3);
        cbPatientForBill.addItem(p1); cbPatientForBill.addItem(p2); cbPatientForBill.addItem(p3);
        cbDoctorForAppt.addItem(d1); cbDoctorForAppt.addItem(d2); cbDoctorForAppt.addItem(d3);

        appts.add(new Appointment("A3001","P1001","D2001","2025-11-05 10:00","ECG check"));
        appts.add(new Appointment("A3002","P1002","D2002","2025-11-06 15:30","Migraine consult"));

        bills.add(new Bill("B4001","P1001", 1200, "Consultation, ECG", LocalDateTime.now().minusDays(1)));
    }

    void refreshAllTables(){
        refreshPatientTable();
        refreshDoctorTable();
        refreshApptTable();
        refreshBillTable();
    }
    void refreshPatientTable(){
        patientModel.setRowCount(0);
        for(Patient p: patients.values())
            patientModel.addRow(new Object[]{p.id,p.name,p.age,p.gender,p.phone,p.address});
    }
    void refreshDoctorTable(){
        doctorModel.setRowCount(0);
        for(Doctor d: doctors.values())
            doctorModel.addRow(new Object[]{d.id,d.name,d.dept,d.phone});
    }
    void refreshApptTable(){
        apptModel.setRowCount(0);
        for(Appointment a: appts){
            Patient p=patients.get(a.patientId);
            Doctor  d=doctors.get(a.doctorId);
            apptModel.addRow(new Object[]{a.id, safeName(p), safeName(d), a.datetime, a.note});
        }
    }
    void refreshBillTable(){
        billModel.setRowCount(0);
        for(Bill b: bills){
            Patient p=patients.get(b.patientId);
            billModel.addRow(new Object[]{b.id, safeName(p), "₹"+df.format(b.amount), b.items, b.time});
        }
    }
    String safeName(Patient p){ return (p==null)?"?":p.name; }
    String safeName(Doctor d){ return (d==null)?"?":d.name; }
    int parseInt(String s){ try{ return Integer.parseInt(s.trim()); }catch(Exception e){ return -1; } }
    double parseDouble(String s){ try{ return Double.parseDouble(s.trim()); }catch(Exception e){ return -1; } }

    void exportBills(){
        String file="bills_"+System.currentTimeMillis()+".txt";
        try(PrintWriter pw=new PrintWriter(new FileWriter(file))){
            pw.println("=== Hospital Bills ===");
            for(Bill b: bills){
                Patient p=patients.get(b.patientId);
                pw.println(b.id+" | "+safeName(p)+" | ₹"+df.format(b.amount)+" | "+b.items+" | "+b.time);
            }
        }catch(Exception ex){ msg("Export failed"); return; }
        msg("Exported: "+file);
    }

    void updateReportText(JTextArea t){
        int pc=patients.size(), dc=doctors.size(), ac=appts.size(), bc=bills.size();
        double total=0; for(Bill b: bills) total+=b.amount;
        t.setText("Hospital Summary Report"+"Total Patients: "+pc+""+"Total Doctors: "+dc+"Appointments Scheduled: "+ac+""+"Bills Generated: "+bc+""+"Total Revenue: ₹"+df.format(total));
    }

    void msg(String s){ JOptionPane.showMessageDialog(this, s); }

    void setGlobalFont(Font f){
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while(keys.hasMoreElements()){
            Object key = keys.nextElement();
            Object val = UIManager.get(key);
            if(val instanceof Font) UIManager.put(key, f);
        }
    }

    public static void main(String[] args){
        SwingUtilities.invokeLater(()-> new HospitalManagementApp().setVisible(true));
    }
}
