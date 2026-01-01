import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * CrimeApp.java
 * - Public: fill a document-style form (name, mobile, area, address, description) and submit anonymously
 * - Admin: login (password "admin123"), view list of reports, view full document, mark as Fake with admin description
 * - Fake marking adds a simulated fine of ₹500 to total fines.
 * - Data persists to files: crimeReports.dat and fines.dat
 */
class CrimeReport implements Serializable {
    private static final long serialVersionUID = 1L;
    int id;
    String name, mobile, area, fullAddress, incidentDescription, createdAt;
    boolean isFake = false, isClosed = false;
    String adminNote = "";

    CrimeReport(int id, String name, String mobile, String area, String fullAddress, String incidentDescription, String createdAt) {
        this.id = id; this.name = name; this.mobile = mobile; this.area = area;
        this.fullAddress = fullAddress; this.incidentDescription = incidentDescription;
        this.createdAt = createdAt;
    }

    public String shortSummary() {
        return String.format("ID:%d | %s | %s%s", id, area, createdAt, isClosed ? " | CLOSED" : "");
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Report ID: ").append(id).append("\n");
        sb.append("Submitted At: ").append(createdAt).append("\n\n");
        sb.append("Reporter Name: ").append(name).append("\n");
        sb.append("Mobile No.: ").append(mobile).append("\n");
        sb.append("Area: ").append(area).append("\n");
        sb.append("Full Address: ").append(fullAddress).append("\n\n");
        sb.append("Incident Description:\n").append(incidentDescription).append("\n\n");
        if (isFake) { sb.append("⚠ MARKED FAKE by Admin\n"); sb.append("Admin Note: ").append(adminNote).append("\n"); }
        else sb.append("Status: Open / Under Review\n");
        if(isClosed) sb.append("✅ CLOSED\n");
        return sb.toString();
    }
}

public class CrimeApp extends JFrame {
    private final String REPORT_FILE = "crimeReports.dat";
    private java.util.List<CrimeReport> reports = new ArrayList<>();
    private int nextId = 1;

    private CardLayout cardLayout = new CardLayout();
    private JPanel mainPanel = new JPanel(cardLayout);

    // Home
    private JPanel homePanel;

    // Public
    private JPanel publicPanel;
    private JTextField tfName, tfMobile, tfArea, tfAddress;
    private JTextArea taIncident;
    private JButton btnSubmitReport, btnPublicBack;

    // Admin
    private JPanel adminPanel;
    private DefaultListModel<String> listModel = new DefaultListModel<>();
    private JList<String> reportList;
    private JTextArea taReportView;
    private JButton btnMarkFake, btnAdminBack, btnRefreshList, btnClearClosed, btnViewFakeReports;

    private final String ADMIN_PASSWORD = "admin123";
    private final int FAKE_FINE_AMOUNT = 500;

    public CrimeApp() {
        super("Crime Reporting & Document Viewer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 600);
        setLocationRelativeTo(null);
        loadData();
        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        buildHomePanel();
        buildPublicPanel();
        buildAdminPanel();
        add(mainPanel);
        cardLayout.show(mainPanel, "HOME");
    }

    // ------------------ HOME ------------------
    private void buildHomePanel() {
        homePanel = new JPanel(new BorderLayout(10, 10));
        JPanel center = new JPanel(new GridBagLayout());
        center.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JLabel title = new JLabel("Crime Reporting System - Document Form");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JButton btnPublic = new JButton("Public: Submit Report (Document Form)");
        btnPublic.setPreferredSize(new Dimension(320, 40));
        btnPublic.addActionListener(e -> showPublicLogin());

        JButton btnAdmin = new JButton("Admin Login");
        btnAdmin.setPreferredSize(new Dimension(180, 36));
        btnAdmin.addActionListener(e -> showAdminLogin());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0; gbc.insets = new Insets(10,10,20,10);
        center.add(title, gbc);
        gbc.gridy++; center.add(btnPublic, gbc);
        gbc.gridy++; center.add(btnAdmin, gbc);

        homePanel.add(center, BorderLayout.CENTER);
        mainPanel.add(homePanel, "HOME");
    }

    // ------------------ PUBLIC FORM ------------------
    private void buildPublicPanel() {
        publicPanel = new JPanel(new BorderLayout(10,10));
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
                "Submit Incident Report", TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 14)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8,8,8,8);
        gbc.anchor = GridBagConstraints.WEST;

        // Row 1: Name
        gbc.gridx=0; gbc.gridy=0;
        formPanel.add(new JLabel("Name:"), gbc);
        gbc.gridx=1; tfName = new JTextField(20); formPanel.add(tfName, gbc);

        // Row 2: Mobile
        gbc.gridx=0; gbc.gridy=1;
        formPanel.add(new JLabel("Mobile No.:"), gbc);
        gbc.gridx=1; tfMobile = new JTextField(14); formPanel.add(tfMobile, gbc);

        // Row 3: Area
        gbc.gridx=0; gbc.gridy=2;
        formPanel.add(new JLabel("Area/Street:"), gbc);
        gbc.gridx=1; tfArea = new JTextField(18); formPanel.add(tfArea, gbc);

        // Row 4: Full Address (city)
        gbc.gridx=0; gbc.gridy=3; gbc.gridwidth=1;
        formPanel.add(new JLabel("City:"), gbc);
        gbc.gridx=1; tfAddress = new JTextField(30); formPanel.add(tfAddress, gbc);

        // Row 5: Incident Description
        gbc.gridx=0; gbc.gridy=4; gbc.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(new JLabel("Incident Description:"), gbc);
        gbc.gridx=1; taIncident = new JTextArea(8, 40);
        taIncident.setLineWrap(true); taIncident.setWrapStyleWord(true);
        JScrollPane spIncident = new JScrollPane(taIncident);
        formPanel.add(spIncident, gbc);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnSubmitReport = new JButton("Submit Report");
        btnPublicBack = new JButton("Logout");
        btnPanel.add(btnSubmitReport); btnPanel.add(btnPublicBack);

        JLabel warn = new JLabel("<html><b>Note:</b> Please enter accurate information. False reports are punishable and may be fined ₹" + FAKE_FINE_AMOUNT + ".</html>");
        warn.setForeground(Color.decode("#8B0000")); warn.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));

        publicPanel.add(formPanel, BorderLayout.CENTER);
        publicPanel.add(warn, BorderLayout.NORTH);
        publicPanel.add(btnPanel, BorderLayout.SOUTH);

        btnSubmitReport.addActionListener(e -> handlePublicSubmit());
        btnPublicBack.addActionListener(e -> cardLayout.show(mainPanel, "HOME"));
        mainPanel.add(publicPanel, "PUBLIC");
    }

    private void resetPublicForm() {
        tfName.setText(""); tfMobile.setText(""); tfArea.setText(""); tfAddress.setText(""); taIncident.setText("");
    }

    private void showPublicLogin() {
        JPanel panel = new JPanel(new GridLayout(5,2,5,5));

        JTextField tfDOB = new JTextField(); JTextField tfAadhar = new JTextField();
        JCheckBox cbTerms = new JCheckBox("I accept Terms & Conditions");

        panel.add(new JLabel("Enter DOB (dd-MM-yyyy):")); panel.add(tfDOB);
        panel.add(new JLabel("Enter Aadhar (XXXX XXXX XXXX):")); panel.add(tfAadhar);
        panel.add(cbTerms);

        JButton btnShowTerms = new JButton("View Terms & Conditions");
        btnShowTerms.addActionListener(e -> showTermsDialog());
        panel.add(btnShowTerms);

        int result = JOptionPane.showConfirmDialog(this, panel, "Public Portal Login",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if(result != JOptionPane.OK_OPTION) return;

        String dob = tfDOB.getText().trim();
        String aadhar = tfAadhar.getText().trim().replaceAll("\\s", "");
        if(!dob.matches("\\d{2}-\\d{2}-\\d{4}")) { JOptionPane.showMessageDialog(this, "Invalid DOB format"); return; }
        if(!aadhar.matches("\\d{12}")) { JOptionPane.showMessageDialog(this, "Invalid Aadhar number"); return; }
        if(!cbTerms.isSelected()) { JOptionPane.showMessageDialog(this, "You must accept Terms & Conditions"); return; }

        resetPublicForm();
        cardLayout.show(mainPanel, "PUBLIC");
    }

    private void showTermsDialog() {
        String text = """
Main Laws and Sections for Spreading Fake Information to Police or Government

1. Section 182 — IPC
Giving false information to a public servant to cause them to use their lawful power wrongly.
Punishment: Up to 6 months imprisonment, or fine up to ₹1,000, or both.
🟢 Example: If someone gives wrong information to a police officer so that another person is investigated or arrested wrongly.

2. Section 177 — IPC
Furnishing false information to a public servant when legally bound to give true information.
Punishment: Up to 6 months imprisonment, or fine up to ₹1,000, or both.
🟢 Example: When asked by the police to give true details during an investigation, and you knowingly lie.

3. Section 203 — IPC
Giving false information about an offense committed.
Punishment: Up to 2 years imprisonment, or fine, or both.
🟢 Example: Someone falsely reports to police that a robbery happened, but it didn’t.

4. Section 211 — IPC
Falsely charging someone with an offense (false FIR or complaint).
Punishment:
- If offense falsely charged is not punishable by death or life imprisonment → up to 2 years imprisonment.
- If offense falsely charged is punishable by death or life imprisonment → up to 7 years imprisonment and fine.
🟢 Example: Filing a fake FIR claiming someone committed murder when they didn’t.

5. Section 505 — IPC
Statements causing public mischief.
Punishment: Up to 3 years imprisonment, or fine, or both.
🟢 Example: Spreading fake news about government actions, communal issues, or law enforcement that could cause public fear or disturbance.

6. Section 66D — IT Act, 2000
Cheating by personation using computer resources or electronic means.
Punishment: Up to 3 years imprisonment and fine up to ₹1 lakh.
🟢 Example: Creating a fake social media account or fake online message pretending to be a government official.

7. Section 54 — Disaster Management Act, 2005
Spreading false alarm or warning during disasters (like COVID-19, floods, etc.)
Punishment: Up to 1 year imprisonment or fine.
🟢 Example: Sharing fake news that a certain area is under lockdown or quarantine when it’s not.

🏛 Indian Penal Code (IPC) – Additional Relevant Sections

Section 197(1)(d) – Imputations Prejudicial to National Integration
Section 212(a) & (b) – Furnishing False Information

💻 Information Technology Act, 2000 (IT Act) – Additional Provisions

Section 66E – Punishment for Violation of Privacy
Section 69A – Power to Issue Directions for Blocking Public Access of Information through Computer Resources

🧾 Bharatiya Nyaya Sanhita (BNS), 2023 – New Penal Code

Section 353 – False or Misleading Statements Causing Public Mischief
Section 111 – Organized Cybercrimes Involving Deepfake Content

🏛 Press and Registration of Periodicals Act, 2023

⚖ Legal Precedents and Developments

Kunal Kamra v. Union of India (2024)
Sahyog Portal Ruling (2025)
""";
        JTextArea ta = new JTextArea(text,20,50);
        ta.setWrapStyleWord(true);
        ta.setLineWrap(true);
        ta.setEditable(false);
        JScrollPane scroll = new JScrollPane(ta);
        JOptionPane.showMessageDialog(this, scroll, "Terms & Conditions", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handlePublicSubmit() {
        String name = tfName.getText().trim();
        String mobile = tfMobile.getText().trim();
        String area = tfArea.getText().trim();
        String city = tfAddress.getText().trim();
        String incident = taIncident.getText().trim();
        if(name.isEmpty() || mobile.isEmpty() || area.isEmpty() || city.isEmpty() || incident.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields");
            return;
        }
        if(!mobile.matches("\\d{10}")) { JOptionPane.showMessageDialog(this, "Invalid mobile number"); return; }

        String now = new SimpleDateFormat("dd-MM-yyyy HH:mm").format(new Date());
        CrimeReport rep = new CrimeReport(nextId++, name, mobile, area, city, incident, now);
        reports.add(rep);
        saveData();
        JOptionPane.showMessageDialog(this, "✅ Report submitted successfully. Thank you.");
        resetPublicForm();
        cardLayout.show(mainPanel, "HOME");
    }

    // ------------------ ADMIN ------------------
    private void buildAdminPanel() {
        adminPanel = new JPanel(new BorderLayout(8,8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnRefreshList = new JButton("Refresh List");
        btnViewFakeReports = new JButton("Fake Reports");
        JButton btnLogout = new JButton("Logout");
        btnClearClosed = new JButton("Clear Closed Cases");

        top.add(btnRefreshList); top.add(btnViewFakeReports); top.add(btnClearClosed); top.add(btnLogout);

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Submitted Reports"));
        reportList = new JList<>(listModel);
        reportList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane listScroll = new JScrollPane(reportList);
        left.add(listScroll, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Report Document (Selected)"));
        taReportView = new JTextArea();
        taReportView.setEditable(false);
        taReportView.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane docScroll = new JScrollPane(taReportView);

        JPanel adminActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnMarkFake = new JButton("Mark as Fake (Write Reason)");
        JButton btnClearSelection = new JButton("Clear Selection");
        adminActions.add(btnMarkFake); adminActions.add(btnClearSelection);

        right.add(docScroll, BorderLayout.CENTER);
        right.add(adminActions, BorderLayout.SOUTH);

        adminPanel.add(top, BorderLayout.NORTH);
        adminPanel.add(left, BorderLayout.WEST);
        adminPanel.add(right, BorderLayout.CENTER);

        btnRefreshList.addActionListener(e -> refreshReportList());
        btnViewFakeReports.addActionListener(e -> showFakeReports());
        btnClearClosed.addActionListener(e -> clearClosedCases());
        btnLogout.addActionListener(e -> cardLayout.show(mainPanel, "HOME"));

        reportList.addListSelectionListener(e -> showSelectedReport());
        btnMarkFake.addActionListener(e -> markSelectedFake());
        btnClearSelection.addActionListener(e -> { reportList.clearSelection(); taReportView.setText(""); });

        mainPanel.add(adminPanel, "ADMIN");
    }

    private void showAdminLogin() {
        JPasswordField pf = new JPasswordField();
        int okCxl = JOptionPane.showConfirmDialog(this, pf, "Enter Admin Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if(okCxl == JOptionPane.OK_OPTION) {
            String pass = new String(pf.getPassword());
            if(ADMIN_PASSWORD.equals(pass)) { refreshReportList(); cardLayout.show(mainPanel, "ADMIN"); }
            else JOptionPane.showMessageDialog(this, "Access Denied ❌", "Auth Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshReportList() {
        listModel.clear();
        for(CrimeReport r : reports) listModel.addElement(r.shortSummary());
        taReportView.setText("");
    }

    private void showSelectedReport() {
        int idx = reportList.getSelectedIndex();
        if(idx<0) { taReportView.setText(""); return; }
        CrimeReport r = reports.get(idx);
        if(r!=null) { taReportView.setText(r.toString()); taReportView.setCaretPosition(0); }
    }

    private void markSelectedFake() {
        int idx = reportList.getSelectedIndex();
        if(idx<0) { JOptionPane.showMessageDialog(this,"Select a report first"); return; }
        CrimeReport r = reports.get(idx);
        String reason = JOptionPane.showInputDialog(this,"Enter admin reason for marking FAKE:");
        if(reason==null || reason.trim().isEmpty()) { JOptionPane.showMessageDialog(this,"Reason required"); return; }
        r.isFake = true; r.adminNote = reason.trim();
        saveData(); refreshReportList(); JOptionPane.showMessageDialog(this,"Report marked as FAKE");
    }

    private void showFakeReports() {
        StringBuilder sb = new StringBuilder();
        for(CrimeReport r: reports) if(r.isFake) sb.append(r.toString()).append("\n---------------------------------\n");
        JTextArea ta = new JTextArea(sb.toString(),20,50);
        ta.setEditable(false); ta.setLineWrap(true); ta.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this,new JScrollPane(ta),"Fake Reports",JOptionPane.INFORMATION_MESSAGE);
    }

    private void clearClosedCases() {
        int count = 0;
        Iterator<CrimeReport> it = reports.iterator();
        while(it.hasNext()) { CrimeReport r = it.next(); if(r.isClosed) { it.remove(); count++; } }
        if(count>0) { saveData(); JOptionPane.showMessageDialog(this,count + " closed cases cleared"); refreshReportList(); }
        else JOptionPane.showMessageDialog(this,"No closed cases to clear"); 
    }

    private void loadData() {
        try(ObjectInputStream ois = new ObjectInputStream(new FileInputStream(REPORT_FILE))) {
            reports = (ArrayList<CrimeReport>)ois.readObject();
            if(!reports.isEmpty()) nextId = reports.get(reports.size()-1).id+1;
        } catch(Exception e) { reports = new ArrayList<>(); }
    }

    private void saveData() {
        try(ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(REPORT_FILE))) {
            oos.writeObject(reports);
        } catch(Exception e) { e.printStackTrace(); }
    }

    public static void main(String[] args) { SwingUtilities.invokeLater(CrimeApp::new); }
}