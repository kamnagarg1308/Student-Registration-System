package StudentRegistrationSys;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.text.*;
import java.time.*;

/**
 * Single-file Student Registration System
 * - Uses Swing + AWT
 * - Stores data in students.csv (comma-separated; commas inside fields replaced with ';')
 * - Auto roll generate: YY0CCC0BB0SSS  (CCC=college code 3 digits, BB=branch code 2 digits, SSS=serial 3 digits)
 * - Features: add, search by roll, update, fee payment, stats (male/female counts & percentages)
 */
public class StudentRegistrationSystem extends JFrame {

    // --- Student model ---
    static class Student {
        String name;
        String roll;
        String course;
        String branch;
        String yearYY;           // last two digits of admission year
        String collegeCode3;     // 3 digits
        String branchCode2;      // 2 digits
        int serial;              // student serial (for branch)
        String gender;
        String studentPhone;
        String parentName;
        String parentPhone;
        String address;          // optional
        double totalFee;
        double paidFee;

        public Student() {}

        public Student(String name, String roll, String course, String branch,
                       String yearYY, String collegeCode3, String branchCode2,
                       int serial, String gender, String studentPhone,
                       String parentName, String parentPhone, String address,
                       double totalFee, double paidFee) {
            this.name = name;
            this.roll = roll;
            this.course = course;
            this.branch = branch;
            this.yearYY = yearYY;
            this.collegeCode3 = collegeCode3;
            this.branchCode2 = branchCode2;
            this.serial = serial;
            this.gender = gender;
            this.studentPhone = studentPhone;
            this.parentName = parentName;
            this.parentPhone = parentPhone;
            this.address = address;
            this.totalFee = totalFee;
            this.paidFee = paidFee;
        }

        public double getBalance() { return totalFee - paidFee; }

        public String toCSVLine() {
            // replace any commas in fields with semicolons to keep CSV simple
            return escape(name) + "," + escape(roll) + "," + escape(course) + "," +
                    escape(branch) + "," + escape(yearYY) + "," + escape(collegeCode3) + "," +
                    escape(branchCode2) + "," + serial + "," + escape(gender) + "," +
                    escape(studentPhone) + "," + escape(parentName) + "," + escape(parentPhone) + "," +
                    escape(address) + "," + totalFee + "," + paidFee;
        }

        public static Student fromCSV(String line) {
            String[] parts = line.split(",", -1);
            if (parts.length < 15) return null;
            try {
                Student s = new Student();
                s.name = unescape(parts[0]);
                s.roll = unescape(parts[1]);
                s.course = unescape(parts[2]);
                s.branch = unescape(parts[3]);
                s.yearYY = unescape(parts[4]);
                s.collegeCode3 = unescape(parts[5]);
                s.branchCode2 = unescape(parts[6]);
                s.serial = Integer.parseInt(parts[7]);
                s.gender = unescape(parts[8]);
                s.studentPhone = unescape(parts[9]);
                s.parentName = unescape(parts[10]);
                s.parentPhone = unescape(parts[11]);
                s.address = unescape(parts[12]);
                s.totalFee = Double.parseDouble(parts[13]);
                s.paidFee = Double.parseDouble(parts[14]);
                return s;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        private static String escape(String s) {
            if (s == null) return "";
            return s.replace(",", ";");
        }

        private static String unescape(String s) {
            if (s == null) return "";
            return s; // previously replaced commas with ; so no reversal needed
        }

        @Override
        public String toString() {
            return String.format("%s | Roll: %s | Course: %s | Branch: %s | Gender: %s | Paid: %.2f/%.2f",
                    name, roll, course, branch, gender, paidFee, totalFee);
        }
    }

    // --- Storage manager ---
    static class Storage {
        private static final String FILE = "students.csv";

        static List<Student> loadAll() {
            List<Student> list = new ArrayList<>();
            File f = new File(FILE);
            if (!f.exists()) return list;
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = br.readLine()) != null) {
                    Student s = Student.fromCSV(line);
                    if (s != null) list.add(s);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return list;
        }

        static synchronized void append(Student s) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE, true))) {
                bw.write(s.toCSVLine());
                bw.newLine();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        static synchronized void saveAll(List<Student> all) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE, false))) {
                for (Student s : all) {
                    bw.write(s.toCSVLine());
                    bw.newLine();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // --- UI components ---
    private JTextField tfName = new JTextField();
    private JTextField tfStudentPhone = new JTextField();
    private JTextField tfParentName = new JTextField();
    private JTextField tfParentPhone = new JTextField();
    private JTextField tfAddress = new JTextField();
    private JComboBox<String> cbCourse;
    private JComboBox<String> cbBranch;
    private JComboBox<String> cbBranchCode; // branch code selection
    private JTextField tfCollegeCode = new JTextField(); // 3-digit numeric
    private JTextField tfTotalFee = new JTextField();
    private JTextField tfPaidFee = new JTextField();
    private JRadioButton rbMale = new JRadioButton("Male");
    private JRadioButton rbFemale = new JRadioButton("Female");
    private JRadioButton rbOther = new JRadioButton("Other");
    private JLabel lblRoll = new JLabel("Auto-generated roll will appear here");
    private JButton btnGenerateRoll = new JButton("Generate Roll");
    private JButton btnRegister = new JButton("Register / Save");
    private JButton btnPayFee = new JButton("Pay Fee (add payment)");
    private JButton btnSearch = new JButton("Search by Roll");
    private JButton btnUpdate = new JButton("Update Selected");
    private JTextField tfSearchRoll = new JTextField();
    private JButton btnShowAll = new JButton("Show All");
    private JComboBox<String> cbSort = new JComboBox<>(new String[]{
            "Sort: Default (Entry Order)",
            "Name (A → Z)",
            "Name (Z → A)",
            "Roll (Ascending)",
            "Roll (Descending)",
            "Paid Fee (High → Low)",
            "Paid Fee (Low → High)"
    });
    private JComboBox<String> cbFilter = new JComboBox<>(new String[]{
            "Filter: All",
            "Male only",
            "Female only",
            "Unpaid Fees only",
            "Course: B.Tech",
            "Course: B.Sc",
            "Course: B.Com",
            "Course: MCA",
            "Course: MBA",
            "Branch: CSE",
            "Branch: ECE",
            "Branch: ME",
            "Branch: CE",
            "Branch: EE",
            "Branch: IT",
            "Branch: Other"
    });
    private JTextArea areaList = new JTextArea();
    private JLabel lblStats = new JLabel("Stats: ");
    private JScrollPane scrollPane;
    private JComboBox<String> cbYearYY; // admission year last two digits
    private JTextField tfRollDisplay = new JTextField(); // also show roll here small
    private JButton btnClear = new JButton("Clear Form");

    // selected student (for update)
    private Student currentSelected = null;

    public StudentRegistrationSystem() {
        super("Student Registration System - Compact UI");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Header
        JLabel header = new JLabel("College Student Registration System", SwingConstants.CENTER);
        header.setFont(new Font("SansSerif", Font.BOLD, 20));
        header.setOpaque(true);
        header.setBackground(new Color(30, 120, 180));
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(100, 50));
        add(header, BorderLayout.NORTH);

        // Left form panel (compact small inputs)
        JPanel left = new JPanel(new GridBagLayout());
        left.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6,6,6,6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: Name
        c.gridx = 0; c.gridy = 0; c.gridwidth = 1; left.add(new JLabel("Name:"), c);
        c.gridx = 1; c.gridy = 0; c.gridwidth = 2; tfName.setPreferredSize(new Dimension(200,22)); left.add(tfName, c);
        c.gridx = 3; c.gridy = 0; c.gridwidth = 1; left.add(new JLabel("Roll:"), c);
        tfRollDisplay.setPreferredSize(new Dimension(220,22));
        tfRollDisplay.setEditable(false);
        c.gridx = 4; c.gridy = 0; c.gridwidth = 2; left.add(tfRollDisplay, c);

        // Row 1: Course & Branch
        c.gridx = 0; c.gridy = 1; c.gridwidth = 1; left.add(new JLabel("Course:"), c);
        String[] courses = {"B.Tech", "B.Sc", "B.Com", "MCA", "MBA", "Other"};
        cbCourse = new JComboBox<>(courses);
        cbCourse.setPreferredSize(new Dimension(200,22));
        c.gridx = 1; c.gridy = 1; c.gridwidth = 2; left.add(cbCourse, c);

        c.gridx = 3; c.gridy = 1; c.gridwidth = 1; left.add(new JLabel("Branch:"), c);
        String[] branches = {"CSE", "ECE", "ME", "CE", "EE", "IT", "Other"};
        cbBranch = new JComboBox<>(branches);
        cbBranch.setPreferredSize(new Dimension(120,22));
        c.gridx = 4; c.gridy = 1; c.gridwidth = 1; left.add(cbBranch, c);

        // Row 2: YearYY and College code & Branch code
        c.gridx = 0; c.gridy = 2; c.gridwidth = 1; left.add(new JLabel("Year (YY):"), c);
        String currentYY = String.format("%02d", Year.now().getValue() % 100);
        String[] yyOptions = new String[6];
        int yyBase = Year.now().getValue() % 100;
        for (int i=0;i<6;i++) yyOptions[i]=String.format("%02d", yyBase - i);
        cbYearYY = new JComboBox<>(yyOptions);
        cbYearYY.setSelectedIndex(0);
        cbYearYY.setPreferredSize(new Dimension(80,22));
        c.gridx = 1; c.gridy = 2; c.gridwidth = 1; left.add(cbYearYY, c);

        c.gridx = 2; c.gridy = 2; c.gridwidth = 1; left.add(new JLabel("College Code (3):"), c);
        tfCollegeCode.setPreferredSize(new Dimension(80,22));
        tfCollegeCode.setText("113"); // default example
        c.gridx = 3; c.gridy = 2; c.gridwidth = 1; left.add(tfCollegeCode, c);

        c.gridx = 4; c.gridy = 2; c.gridwidth = 1; left.add(new JLabel("Branch Code (2):"), c);
        String[] branchCodes = {"01","02","03","04","05","06","13"}; // example mapping
        cbBranchCode = new JComboBox<>(branchCodes);
        cbBranchCode.setPreferredSize(new Dimension(80,22));
        c.gridx = 5; c.gridy = 2; c.gridwidth = 1; left.add(cbBranchCode, c);

        // Row 3: Generate roll button
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; btnGenerateRoll.setPreferredSize(new Dimension(160,26)); left.add(btnGenerateRoll, c);
        btnGenerateRoll.addActionListener(e -> {
            String gen = generateRoll();
            tfRollDisplay.setText(gen);
            lblRoll.setText("Generated: " + gen);
        });

        c.gridx = 2; c.gridy = 3; c.gridwidth = 4; lblRoll.setForeground(Color.DARK_GRAY); left.add(lblRoll, c);

        // Row 4: Gender & phones
        c.gridx = 0; c.gridy = 4; c.gridwidth = 1; left.add(new JLabel("Gender:"), c);
        JPanel pGender = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbMale); bg.add(rbFemale); bg.add(rbOther);
        rbMale.setSelected(true);
        rbMale.setPreferredSize(new Dimension(70,20));
        rbFemale.setPreferredSize(new Dimension(80,20));
        rbOther.setPreferredSize(new Dimension(70,20));
        pGender.add(rbMale); pGender.add(rbFemale); pGender.add(rbOther);
        c.gridx = 1; c.gridy = 4; c.gridwidth = 2; left.add(pGender, c);

        c.gridx = 3; c.gridy = 4; c.gridwidth = 1; left.add(new JLabel("Student Phone:"), c);
        tfStudentPhone.setPreferredSize(new Dimension(150,22));
        c.gridx = 4; c.gridy = 4; c.gridwidth = 2; left.add(tfStudentPhone, c);

        // Row 5: Parent details
        c.gridx = 0; c.gridy = 5; c.gridwidth = 1; left.add(new JLabel("Parent Name:"), c);
        tfParentName.setPreferredSize(new Dimension(200,22));
        c.gridx = 1; c.gridy = 5; c.gridwidth = 2; left.add(tfParentName, c);

        c.gridx = 3; c.gridy = 5; c.gridwidth = 1; left.add(new JLabel("Parent Phone:"), c);
        tfParentPhone.setPreferredSize(new Dimension(150,22));
        c.gridx = 4; c.gridy = 5; c.gridwidth = 2; left.add(tfParentPhone, c);

        // Row 6: Address optional
        c.gridx = 0; c.gridy = 6; c.gridwidth = 1; left.add(new JLabel("Address (optional):"), c);
        tfAddress.setPreferredSize(new Dimension(420,22));
        c.gridx = 1; c.gridy = 6; c.gridwidth = 5; left.add(tfAddress, c);

        // Row 7: Fees
        c.gridx = 0; c.gridy = 7; c.gridwidth = 1; left.add(new JLabel("Total Fee:"), c);
        tfTotalFee.setPreferredSize(new Dimension(120,22));
        tfTotalFee.setText("0");
        c.gridx = 1; c.gridy = 7; c.gridwidth = 1; left.add(tfTotalFee, c);

        c.gridx = 2; c.gridy = 7; c.gridwidth = 1; left.add(new JLabel("Paid Fee:"), c);
        tfPaidFee.setPreferredSize(new Dimension(120,22));
        tfPaidFee.setText("0");
        c.gridx = 3; c.gridy = 7; c.gridwidth = 1; left.add(tfPaidFee, c);

        c.gridx = 4; c.gridy = 7; c.gridwidth = 2;
        btnPayFee.setPreferredSize(new Dimension(140,26));
        left.add(btnPayFee, c);

        // Row 8: Buttons: Register, Update, Clear
        c.gridx = 0; c.gridy = 8; c.gridwidth = 1;
        btnRegister.setPreferredSize(new Dimension(120,28));
        left.add(btnRegister, c);
        c.gridx = 1; c.gridy = 8; c.gridwidth = 1;
        btnUpdate.setPreferredSize(new Dimension(140,28));
        left.add(btnUpdate, c);
        c.gridx = 2; c.gridy = 8; c.gridwidth = 1;
        btnClear.setPreferredSize(new Dimension(110,28));
        left.add(btnClear, c);

        // Row 9: Search field & button
        c.gridx = 0; c.gridy = 9; c.gridwidth = 1; left.add(new JLabel("Search Roll:"), c);
        tfSearchRoll.setPreferredSize(new Dimension(240,22));
        c.gridx = 1; c.gridy = 9; c.gridwidth = 2; left.add(tfSearchRoll, c);
        btnSearch.setPreferredSize(new Dimension(140,26));
        c.gridx = 3; c.gridy = 9; c.gridwidth = 1; left.add(btnSearch, c);

        // Attach action listeners
        btnRegister.addActionListener(e -> handleRegister());
        btnPayFee.addActionListener(e -> handlePayFee());
        btnSearch.addActionListener(e -> handleSearch());
        btnUpdate.addActionListener(e -> handleUpdate());
        btnShowAll.addActionListener(e -> refreshListAndStats());
        btnClear.addActionListener(e -> clearForm());

        // Right panel: list and stats
        JPanel right = new JPanel(new BorderLayout(8,8));
        right.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        areaList.setEditable(false);
        areaList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        scrollPane = new JScrollPane(areaList);
        scrollPane.setPreferredSize(new Dimension(430, 430));
        right.add(scrollPane, BorderLayout.CENTER);

        JPanel topRight = new JPanel(new BorderLayout(5,5));
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        controlPanel.add(cbFilter);
        controlPanel.add(cbSort);
        controlPanel.add(btnShowAll);
        topRight.add(lblStats, BorderLayout.CENTER);
        topRight.add(controlPanel, BorderLayout.EAST);
        right.add(topRight, BorderLayout.NORTH);

        // Auto-refresh when sort or filter changes
        cbSort.addActionListener(e -> refreshListAndStats());
        cbFilter.addActionListener(e -> refreshListAndStats());


        // Bottom info label
        JLabel help = new JLabel("<html><small>Roll format: YY0CCC0BB0SSS (e.g., 25 0 113 0 13 0 001 -> compact: 2501130130001)</small></html>");
        right.add(help, BorderLayout.SOUTH);

        // Combine left & right
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(550);
        add(split, BorderLayout.CENTER);

        // initial load
        refreshListAndStats();

        setVisible(true);
    }

    // --- Utility & handlers ---

    private void clearForm() {
        tfName.setText("");
        tfStudentPhone.setText("");
        tfParentName.setText("");
        tfParentPhone.setText("");
        tfAddress.setText("");
        tfTotalFee.setText("0");
        tfPaidFee.setText("0");
        tfRollDisplay.setText("");
        lblRoll.setText("Auto-generated roll will appear here");
        currentSelected = null;
        rbMale.setSelected(true);
    }

    private String generateRoll() {
        // Build according to spec: YY0CCC0BB0SSS
        String yy = (String) cbYearYY.getSelectedItem();
        String college = tfCollegeCode.getText().trim();
        String branchCodeStr = (String) cbBranchCode.getSelectedItem();
        // normalize lengths
        college = padLeftDigits(college, 3);
        branchCodeStr = padLeftDigits(branchCodeStr, 2);

        // determine next serial for this branch (based on existing CSV)
        List<Student> all = Storage.loadAll();
        int maxSerial = 0;
        for (Student s : all) {
            if (s.yearYY.equals(yy) && s.collegeCode3.equals(college) && s.branchCode2.equals(branchCodeStr)) {
                if (s.serial > maxSerial) maxSerial = s.serial;
            }
        }
        int nextSerial = maxSerial + 1;
        String serialStr = padLeftDigits(String.valueOf(nextSerial), 3);

        // assemble: YY + "0" + CCC + "0" + BB + "0" + SSS
        String roll = yy + "0" + college + "0" + branchCodeStr + "0" + serialStr;
        return roll;
    }

    private static String padLeftDigits(String s, int len) {
        if (s == null) s = "";
        s = s.replaceAll("\\D", "");
        while (s.length() < len) s = "0" + s;
        if (s.length() > len) s = s.substring(s.length() - len);
        return s;
    }

    private void handleRegister() {
        try {
            String name = tfName.getText().trim();
            if (name.isEmpty()) { JOptionPane.showMessageDialog(this, "Name required"); return; }
            String roll = tfRollDisplay.getText().trim();
            if (roll.isEmpty()) {
                roll = generateRoll();
                tfRollDisplay.setText(roll);
            }
            String course = (String) cbCourse.getSelectedItem();
            String branch = (String) cbBranch.getSelectedItem();
            String yearYY = (String) cbYearYY.getSelectedItem();
            String college3 = padLeftDigits(tfCollegeCode.getText().trim(), 3);
            String branch2 = padLeftDigits((String)cbBranchCode.getSelectedItem(), 2);

            int serial = extractSerialFromRoll(roll);
            String gender = rbMale.isSelected() ? "Male" : (rbFemale.isSelected() ? "Female" : "Other");
            String studentPhone = tfStudentPhone.getText().trim();
            String parentName = tfParentName.getText().trim();
            String parentPhone = tfParentPhone.getText().trim();
            String address = tfAddress.getText().trim();
            double totalFee = parseDoubleOrZero(tfTotalFee.getText().trim());
            double paidFee = parseDoubleOrZero(tfPaidFee.getText().trim());

            // validations
            if (!studentPhone.matches("\\d{10}") && !studentPhone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Student phone should be 10 digits (or leave empty)");
                return;
            }
            if (!parentPhone.matches("\\d{10}") && !parentPhone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Parent phone should be 10 digits (or leave empty)");
                return;
            }
            if (!parentPhone.isEmpty() && !studentPhone.isEmpty() && parentPhone.equals(studentPhone)) {
                JOptionPane.showMessageDialog(this, "Parent phone cannot be same as student phone");
                return;
            }

            // prevent duplicate roll
            List<Student> all = Storage.loadAll();
            for (Student s : all) {
                if (s.roll.equals(roll)) {
                    // if updating currentSelected, allow; else error
                    if (currentSelected == null || !currentSelected.roll.equals(roll)) {
                        JOptionPane.showMessageDialog(this, "Roll already exists. Try search and update instead.");
                        return;
                    }
                }
            }

            Student st = new Student(name, roll, course, branch, yearYY, college3, branch2, serial,
                    gender, studentPhone, parentName, parentPhone, address, totalFee, paidFee);

            if (currentSelected != null && currentSelected.roll.equals(roll)) {
                // Update existing
                // replace in list
                boolean replaced = false;
                for (int i=0;i<all.size();i++) {
                    if (all.get(i).roll.equals(roll)) {
                        all.set(i, st);
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) all.add(st);
                Storage.saveAll(all);
                JOptionPane.showMessageDialog(this, "Student updated successfully.");
            } else {
                // Append new
                Storage.append(st);
                JOptionPane.showMessageDialog(this, "Student registered successfully.");
            }

            refreshListAndStats();
            clearForm();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void handlePayFee() {
        // Add paid amount to existing student (search by roll)
        String roll = tfRollDisplay.getText().trim();
        if (roll.isEmpty()) roll = tfSearchRoll.getText().trim();
        if (roll.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter or generate roll to apply payment."); return; }
        double add = parseDoubleOrZero(tfPaidFee.getText().trim());
        if (add <= 0) { JOptionPane.showMessageDialog(this, "Enter amount to add in Paid Fee field."); return; }

        List<Student> all = Storage.loadAll();
        boolean found = false;
        for (Student s : all) {
            if (s.roll.equals(roll)) {
                s.paidFee += add;
                if (s.paidFee > s.totalFee) s.paidFee = s.totalFee;
                found = true;
                break;
            }
        }
        if (!found) {
            JOptionPane.showMessageDialog(this, "Roll not found. Register first or check roll.");
            return;
        }
        Storage.saveAll(all);
        JOptionPane.showMessageDialog(this, "Payment applied.");
        refreshListAndStats();
    }

    private void handleSearch() {
        String roll = tfSearchRoll.getText().trim();
        if (roll.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter roll to search."); return; }
        List<Student> all = Storage.loadAll();
        Student found = null;
        for (Student s : all) {
            if (s.roll.equals(roll)) { found = s; break; }
        }
        if (found == null) {
            JOptionPane.showMessageDialog(this, "Student not found.");
            return;
        }
        currentSelected = found;
        populateFormWith(found);
        areaList.setText("Found:\n" + found.toString());
    }

    private void handleUpdate() {
        if (currentSelected == null) {
            JOptionPane.showMessageDialog(this, "First search and select a student to update.");
            return;
        }
        // After editing fields, call handleRegister which detects currentSelected
        handleRegister();
    }

    private void populateFormWith(Student s) {
        tfName.setText(s.name);
        tfRollDisplay.setText(s.roll);
        cbCourse.setSelectedItem(s.course);
        cbBranch.setSelectedItem(s.branch);
        cbYearYY.setSelectedItem(s.yearYY);
        tfCollegeCode.setText(s.collegeCode3);
        cbBranchCode.setSelectedItem(padLeftDigits(s.branchCode2,2));
        if ("Male".equalsIgnoreCase(s.gender)) rbMale.setSelected(true);
        else if ("Female".equalsIgnoreCase(s.gender)) rbFemale.setSelected(true);
        else rbOther.setSelected(true);
        tfStudentPhone.setText(s.studentPhone);
        tfParentName.setText(s.parentName);
        tfParentPhone.setText(s.parentPhone);
        tfAddress.setText(s.address);
        tfTotalFee.setText(String.format("%.2f", s.totalFee));
        tfPaidFee.setText(String.format("%.2f", s.paidFee));
    }

    private void refreshListAndStats() {
        List<Student> all = Storage.loadAll();
        String filterType = (String) cbFilter.getSelectedItem();
        if (filterType != null) {
            all.removeIf(s -> {
                switch (filterType) {
                    case "Male only": return !"Male".equalsIgnoreCase(s.gender);
                    case "Female only": return !"Female".equalsIgnoreCase(s.gender);
                    case "Unpaid Fees only": return s.getBalance() <= 0;
                    case "Course: B.Tech": return !"B.Tech".equalsIgnoreCase(s.course);
                    case "Course: B.Sc": return !"B.Sc".equalsIgnoreCase(s.course);
                    case "Course: B.Com": return !"B.Com".equalsIgnoreCase(s.course);
                    case "Course: MCA": return !"MCA".equalsIgnoreCase(s.course);
                    case "Course: MBA": return !"MBA".equalsIgnoreCase(s.course);
                    case "Branch: CSE": return !"CSE".equalsIgnoreCase(s.branch);
                    case "Branch: ECE": return !"ECE".equalsIgnoreCase(s.branch);
                    case "Branch: ME": return !"ME".equalsIgnoreCase(s.branch);
                    case "Branch: CE": return !"CE".equalsIgnoreCase(s.branch);
                    case "Branch: EE": return !"EE".equalsIgnoreCase(s.branch);
                    case "Branch: IT": return !"IT".equalsIgnoreCase(s.branch);
                    case "Branch: Other": return !"Other".equalsIgnoreCase(s.branch);
                    default: return false; // "All" = no filter
                }
            });
        }

        // --- Apply sorting next ---
        String sortType = (String) cbSort.getSelectedItem();
        if (sortType != null) {
            switch (sortType) {
                case "Name (A → Z)" -> all.sort(Comparator.comparing(s -> s.name.toLowerCase()));
                case "Name (Z → A)" -> all.sort(Comparator.comparing((Student s) -> s.name.toLowerCase()).reversed());
                case "Roll (Ascending)" -> all.sort(Comparator.comparing(s -> s.roll));
                case "Roll (Descending)" -> all.sort(Comparator.comparing((Student s) -> s.roll).reversed());
                case "Paid Fee (High → Low)" -> all.sort(Comparator.comparingDouble((Student s) -> s.paidFee).reversed());
                case "Paid Fee (Low → High)" -> all.sort(Comparator.comparingDouble(s -> s.paidFee));
                default -> { /* No sorting (entry order) */ }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Total students: ").append(all.size()).append("\n\n");
        int male=0,female=0,other=0;
        for (Student s : all) {
            sb.append(s.toString()).append("\n");
            if ("Male".equalsIgnoreCase(s.gender)) male++;
            else if ("Female".equalsIgnoreCase(s.gender)) female++;
            else other++;
        }
        double total = all.size() == 0 ? 1 : all.size();
        String stats = String.format("<html>Total: %d &nbsp;&nbsp; Male: %d (%.1f%%) &nbsp;&nbsp; Female: %d (%.1f%%) &nbsp;&nbsp; Other: %d (%.1f%%)</html>",
                all.size(), male, (male*100.0)/total, female, (female*100.0)/total, other, (other*100.0)/total);
        lblStats.setText(stats);
        areaList.setText(sb.toString());
    }

    private static int extractSerialFromRoll(String roll) {
        // roll = YY0CCC0BB0SSS
        // find last part after last '0'
        if (roll == null || !roll.contains("0")) return 1;
        String[] parts = roll.split("0");
        String last = parts[parts.length - 1];
        try { return Integer.parseInt(last); } catch (Exception e) { return 1; }
    }

    private static double parseDoubleOrZero(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0.0; }
    }

    // --- main ---
    public static void main(String[] args) {
        // ensure small UI scale on some systems
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored){}
        SwingUtilities.invokeLater(() -> new StudentRegistrationSystem());
    }
}
