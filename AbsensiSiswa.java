/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Aplikasi Absensi Siswa Sederhana (Java Swing).
 * Data disimpan otomatis ke file CSV: siswa.csv dan absensi.csv
 * (dibuat di folder project saat aplikasi dijalankan).
 */
public class AbsensiSiswa extends JFrame {

    private static final String FILE_SISWA = "siswa.csv";
    private static final String FILE_ABSEN = "absensi.csv";
    private static final String[] STATUS = {"Hadir", "Izin", "Sakit", "Alpha"};

    // siswa: {nis, nama, kelas} | absen: {tanggal, nis, status}
    private final List<String[]> siswa = new ArrayList<>();
    private final List<String[]> absen = new ArrayList<>();

    // Tab Data Siswa
    private JTextField txtNis, txtNama, txtKelas;
    private DefaultTableModel modelSiswa;
    private JTable tblSiswa;

    // Tab Absensi
    private JTextField txtTanggal;
    private JComboBox<String> cmbKelas;
    private DefaultTableModel modelAbsen;
    private JTable tblAbsen;

    // Tab Rekap
    private DefaultTableModel modelRekap;

    public AbsensiSiswa() {
        super("Aplikasi Absensi Siswa");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 560);
        setLocationRelativeTo(null);

        muatData();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Data Siswa", buatPanelSiswa());
        tabs.addTab("Absensi", buatPanelAbsensi());
        tabs.addTab("Rekap", buatPanelRekap());
        tabs.addChangeListener(e -> {
            refreshKelas();
            refreshRekap();
        });
        add(tabs);

        refreshTabelSiswa();
        refreshKelas();
        refreshRekap();
    }

    // ===================== PANEL DATA SISWA =====================
    private JPanel buatPanelSiswa() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        txtNis = new JTextField(10);
        txtNama = new JTextField(18);
        txtKelas = new JTextField(6);
        JButton btnTambah = new JButton("Tambah");
        JButton btnHapus = new JButton("Hapus Terpilih");

        form.add(new JLabel("NIM:"));
        form.add(txtNis);
        form.add(new JLabel("Nama:"));
        form.add(txtNama);
        form.add(new JLabel("Kelas:"));
        form.add(txtKelas);
        form.add(btnTambah);
        form.add(btnHapus);

        modelSiswa = new DefaultTableModel(new String[]{"NIM", "Nama", "Kelas"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        tblSiswa = new JTable(modelSiswa);
        tblSiswa.setRowHeight(24);

        btnTambah.addActionListener(e -> tambahSiswa());
        btnHapus.addActionListener(e -> hapusSiswa());

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(tblSiswa), BorderLayout.CENTER);
        return panel;
    }

    private void tambahSiswa() {
        String nis = bersihkan(txtNis.getText());
        String nama = bersihkan(txtNama.getText());
        String kelas = bersihkan(txtKelas.getText()).toUpperCase();

        if (nis.isEmpty() || nama.isEmpty() || kelas.isEmpty()) {
            pesan("NIM, Nama, dan Kelas wajib diisi.");
            return;
        }
        for (String[] s : siswa) {
            if (s[0].equals(nis)) {
                pesan("NIM " + nis + " sudah terdaftar.");
                return;
            }
        }
        siswa.add(new String[]{nis, nama, kelas});
        simpanSiswa();
        refreshTabelSiswa();
        refreshKelas();
        txtNis.setText("");
        txtNama.setText("");
        txtNis.requestFocus();
    }

    private void hapusSiswa() {
        int row = tblSiswa.getSelectedRow();
        if (row < 0) {
            pesan("Pilih siswa yang ingin dihapus.");
            return;
        }
        String nis = (String) modelSiswa.getValueAt(row, 0);
        String nama = (String) modelSiswa.getValueAt(row, 1);
        int ok = JOptionPane.showConfirmDialog(this,
                "Hapus " + nama + " beserta seluruh riwayat absensinya?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        siswa.removeIf(s -> s[0].equals(nis));
        absen.removeIf(a -> a[1].equals(nis));
        simpanSiswa();
        simpanAbsen();
        refreshTabelSiswa();
        refreshKelas();
    }

    private void refreshTabelSiswa() {
        modelSiswa.setRowCount(0);
        for (String[] s : siswa) modelSiswa.addRow(s);
    }

    // ===================== PANEL ABSENSI =====================
    private JPanel buatPanelAbsensi() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        txtTanggal = new JTextField(LocalDate.now().toString(), 9);
        cmbKelas = new JComboBox<>();
        JButton btnMuat = new JButton("Muat Daftar");
        JButton btnSemuaHadir = new JButton("Semua Hadir");
        JButton btnSimpan = new JButton("Simpan Absensi");

        atas.add(new JLabel("Tanggal (yyyy-MM-dd):"));
        atas.add(txtTanggal);
        atas.add(new JLabel("Kelas:"));
        atas.add(cmbKelas);
        atas.add(btnMuat);
        atas.add(btnSemuaHadir);
        atas.add(btnSimpan);

        modelAbsen = new DefaultTableModel(new String[]{"NIM", "Nama", "Kelas", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return c == 3; // hanya kolom Status yang bisa diubah
            }
        };
        tblAbsen = new JTable(modelAbsen);
        tblAbsen.setRowHeight(24);
        tblAbsen.getColumnModel().getColumn(3)
                .setCellEditor(new DefaultCellEditor(new JComboBox<>(STATUS)));

        btnMuat.addActionListener(e -> muatDaftarAbsen());
        btnSemuaHadir.addActionListener(e -> {
            for (int i = 0; i < modelAbsen.getRowCount(); i++) modelAbsen.setValueAt("Hadir", i, 3);
        });
        btnSimpan.addActionListener(e -> simpanAbsensiHariIni());

        panel.add(atas, BorderLayout.NORTH);
        panel.add(new JScrollPane(tblAbsen), BorderLayout.CENTER);
        return panel;
    }

    private String ambilTanggal() {
        try {
            return LocalDate.parse(txtTanggal.getText().trim()).toString();
        } catch (DateTimeParseException ex) {
            pesan("Format tanggal salah. Gunakan yyyy-MM-dd, contoh: 2026-12-14");
            return null;
        }
    }

    private void muatDaftarAbsen() {
        String tgl = ambilTanggal();
        if (tgl == null) return;
        String kelas = (String) cmbKelas.getSelectedItem();

        modelAbsen.setRowCount(0);
        for (String[] s : siswa) {
            if (kelas != null && !kelas.equals("Semua") && !s[2].equals(kelas)) continue;
            String status = "Hadir"; // default
            for (String[] a : absen) {
                if (a[0].equals(tgl) && a[1].equals(s[0])) {
                    status = a[2];
                    break;
                }
            }
            modelAbsen.addRow(new Object[]{s[0], s[1], s[2], status});
        }
        if (modelAbsen.getRowCount() == 0) pesan("Belum ada siswa untuk kelas ini.");
    }

    private void simpanAbsensiHariIni() {
        if (tblAbsen.isEditing()) tblAbsen.getCellEditor().stopCellEditing();
        String tgl = ambilTanggal();
        if (tgl == null) return;
        if (modelAbsen.getRowCount() == 0) {
            pesan("Klik 'Muat Daftar' terlebih dahulu.");
            return;
        }
        for (int i = 0; i < modelAbsen.getRowCount(); i++) {
            String nis = (String) modelAbsen.getValueAt(i, 0);
            String status = (String) modelAbsen.getValueAt(i, 3);
            absen.removeIf(a -> a[0].equals(tgl) && a[1].equals(nis)); // timpa data lama
            absen.add(new String[]{tgl, nis, status});
        }
        simpanAbsen();
        refreshRekap();
        pesan("Absensi tanggal " + tgl + " berhasil disimpan.");
    }

    private void refreshKelas() {
        if (cmbKelas == null) return;
        Object terpilih = cmbKelas.getSelectedItem();
        TreeSet<String> kelasSet = new TreeSet<>();
        for (String[] s : siswa) kelasSet.add(s[2]);
        cmbKelas.removeAllItems();
        cmbKelas.addItem("Semua");
        for (String k : kelasSet) cmbKelas.addItem(k);
        if (terpilih != null) cmbKelas.setSelectedItem(terpilih);
    }

    // ===================== PANEL REKAP =====================
    private JPanel buatPanelRekap() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        modelRekap = new DefaultTableModel(
                new String[]{"NIM", "Nama", "Kelas", "Hadir", "Izin", "Sakit", "Alpha", "% Hadir"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tbl = new JTable(modelRekap);
        tbl.setRowHeight(24);

        JButton btnSegarkan = new JButton("Segarkan");
        btnSegarkan.addActionListener(e -> refreshRekap());
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(btnSegarkan);

        panel.add(atas, BorderLayout.NORTH);
        panel.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return panel;
    }

    private void refreshRekap() {
        if (modelRekap == null) return;
        modelRekap.setRowCount(0);
        for (String[] s : siswa) {
            int h = 0, i = 0, sk = 0, al = 0;
            for (String[] a : absen) {
                if (!a[1].equals(s[0])) continue;
                switch (a[2]) {
                    case "Hadir": h++; break;
                    case "Izin": i++; break;
                    case "Sakit": sk++; break;
                    default: al++; break;
                }
            }
            int total = h + i + sk + al;
            String persen = total == 0 ? "-" : String.format("%.0f%%", h * 100.0 / total);
            modelRekap.addRow(new Object[]{s[0], s[1], s[2], h, i, sk, al, persen});
        }
    }

    // ===================== PENYIMPANAN FILE =====================
    private void muatData() {
        bacaCsv(FILE_SISWA, siswa, 3);
        bacaCsv(FILE_ABSEN, absen, 3);
    }

    private void simpanSiswa() {
        tulisCsv(FILE_SISWA, siswa);
    }

    private void simpanAbsen() {
        tulisCsv(FILE_ABSEN, absen);
    }

    private void bacaCsv(String file, List<String[]> tujuan, int jumlahKolom) {
        if (!Files.exists(Paths.get(file))) return;
        try {
            for (String baris : Files.readAllLines(Paths.get(file), StandardCharsets.UTF_8)) {
                String[] p = baris.split(";", -1);
                if (p.length == jumlahKolom) tujuan.add(p);
            }
        } catch (IOException ex) {
            pesan("Gagal membaca " + file + ": " + ex.getMessage());
        }
    }

    private void tulisCsv(String file, List<String[]> data) {
        List<String> baris = new ArrayList<>();
        for (String[] d : data) baris.add(String.join(";", d));
        try {
            Files.write(Paths.get(file), baris, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            pesan("Gagal menyimpan " + file + ": " + ex.getMessage());
        }
    }

    // ===================== UTILITAS =====================
    private String bersihkan(String teks) {
        return teks.trim().replace(";", " ");
    }

    private void pesan(String teks) {
        JOptionPane.showMessageDialog(this, teks);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new AbsensiSiswa().setVisible(true);
        });
    }
}