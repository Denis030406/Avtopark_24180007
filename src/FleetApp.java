import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Курсова работа: автопарк на транспортна фирма. Java Swing + JDBC. */
public final class FleetApp extends JFrame {
    private static final long serialVersionUID = 1L;
    private final Properties config;
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel status = new JLabel("Данните не са заредени.");

    public FleetApp(Properties config) {
        super("Автопарк на транспортна фирма");
        this.config = config;

        // JTable показва данните. Промените в нея не се записват автоматично в SQL.
        // Затова клетките са само за четене, а добавянето става през отделна форма.
        model = new DefaultTableModel(new String[] {
            "ID", "Рег. номер", "Марка", "Модел", "Година", "Пробег (км)"
        }, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 0 || column == 4 || column == 5
                    ? Integer.class : String.class;
            }
        };
        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(180);

        JButton add = new JButton("Добави");
        JButton refresh = new JButton("Покажи / обнови");
        JButton delete = new JButton("Изтрий избрания");
        add.addActionListener(event -> showAddDialog());
        refresh.addActionListener(event -> refreshTable());
        delete.addActionListener(event -> deleteSelected());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(refresh);
        buttons.add(delete);
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(buttons, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(status, BorderLayout.SOUTH);
        setContentPane(content);
        setJMenuBar(createMenuBar());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 480);
        setMinimumSize(new java.awt.Dimension(760, 360));
        setLocationRelativeTo(null);
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("Файл");
        JMenu data = new JMenu("Данни");
        JMenu help = new JMenu("Помощ");
        JMenuItem exit = new JMenuItem("Изход");
        JMenuItem add = new JMenuItem("Добавяне на автомобил");
        JMenuItem select = new JMenuItem("Показване / обновяване");
        JMenuItem delete = new JMenuItem("Изтриване на избрания автомобил");
        JMenuItem about = new JMenuItem("За приложението");
        exit.addActionListener(event -> System.exit(0));
        add.addActionListener(event -> showAddDialog());
        select.addActionListener(event -> refreshTable());
        delete.addActionListener(event -> deleteSelected());
        about.addActionListener(event -> JOptionPane.showMessageDialog(this,
            "Курсова работа по Основи на програмирането\n\n"
            + "Тема: Автопарк на транспортна фирма\n"
            + "Изготвил: Денислав Емилов Евтимов\n"
            + "Факултетен номер: 24180007\n"
            + "Група: 1970\n\n"
            + "Java Swing, JDBC и MS SQL Server",
            "За приложението", JOptionPane.INFORMATION_MESSAGE));
        file.add(exit);
        data.add(add);
        data.add(select);
        data.addSeparator();
        data.add(delete);
        help.add(about);
        bar.add(file);
        bar.add(data);
        bar.add(help);
        return bar;
    }

    // Новата връзка се затваря от try-with-resources в извикващия метод.
    private Connection openConnection() throws SQLException {
        Properties credentials = new Properties();
        credentials.setProperty("user", config.getProperty("user"));
        credentials.setProperty("password", config.getProperty("password", ""));
        credentials.setProperty("loginTimeout", "5");
        return DriverManager.getConnection(config.getProperty("url"), credentials);
    }

    /** SELECT: чете всички автомобили, подредени по първичен ключ. */
    private List<Object[]> selectData() throws SQLException {
        String sql = "SELECT id, registration_number, brand, model, "
            + "production_year, mileage_km FROM dbo.vehicles ORDER BY id";
        List<Object[]> rows = new ArrayList<>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new Object[] {
                        result.getInt("id"), result.getString("registration_number"),
                        result.getString("brand"), result.getString("model"),
                        result.getInt("production_year"), result.getInt("mileage_km")
                    });
                }
            }
        }
        return rows;
    }

    private void refreshTable() {
        try {
            // Старите редове се махат само след успешно прочитане от базата.
            List<Object[]> rows = selectData();
            model.setRowCount(0);
            for (Object[] row : rows) {
                model.addRow(row);
            }
            status.setText("Брой автомобили: " + rows.size());
        } catch (SQLException exception) {
            status.setText("Обновяването е неуспешно. Показаните данни може да са стари.");
            showDatabaseError(exception);
        }
    }

    /** INSERT: стойностите се подават като параметри, а не се слепват със SQL. */
    private void insertData(String registration, String brand, String vehicleModel,
                            int year, int mileage) throws SQLException {
        String sql = "INSERT INTO dbo.vehicles "
            + "(registration_number, brand, model, production_year, mileage_km) "
            + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            statement.setString(1, registration);
            statement.setString(2, brand);
            statement.setString(3, vehicleModel);
            statement.setInt(4, year);
            statement.setInt(5, mileage);
            statement.executeUpdate();
        }
    }

    private void showAddDialog() {
        JDialog dialog = new JDialog(this, "Добавяне на автомобил", true);
        JPanel fields = new JPanel(new GridLayout(5, 2, 10, 10));
        fields.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        String[] labels = {"Регистрационен номер:", "Марка:", "Модел:",
                           "Година (1900-2100):", "Пробег (км):"};
        JTextField[] inputs = new JTextField[5];
        for (int i = 0; i < inputs.length; i++) {
            fields.add(new JLabel(labels[i]));
            inputs[i] = new JTextField(22);
            fields.add(inputs[i]);
        }
        JButton save = new JButton("Запази");
        JButton cancel = new JButton("Отказ");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        buttons.add(cancel);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            try {
                String registration = requiredText(inputs[0].getText(),
                    "Регистрационен номер", 20).toUpperCase(Locale.ROOT);
                // Проверяваме дължината отново: upper-case може да разшири символ.
                registration = requiredText(registration, "Регистрационен номер", 20);
                String brand = requiredText(inputs[1].getText(), "Марка", 40);
                String vehicleModel = requiredText(inputs[2].getText(), "Модел", 60);
                int year = parseNumber(inputs[3].getText(), "Година", 1900, 2100);
                int mileage = parseNumber(inputs[4].getText(), "Пробег", 0,
                    Integer.MAX_VALUE);
                insertData(registration, brand, vehicleModel, year, mileage);
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Автомобилът е добавен.");
                // Ако това обновяване не успее, записът вече е добавен в базата.
                refreshTable();
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(),
                    "Проверете данните", JOptionPane.WARNING_MESSAGE);
            } catch (SQLException exception) {
                showDatabaseError(exception);
            }
        });
        dialog.add(fields, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /** DELETE: връща броя на изтритите редове. */
    private int deleteData(int id) throws SQLException {
        String sql = "DELETE FROM dbo.vehicles WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    private void deleteSelected() {
        int selected = table.getSelectedRow();
        if (selected == -1) {
            JOptionPane.showMessageDialog(this, "Първо изберете автомобил от таблицата.");
            return;
        }
        // След сортиране видимият ред може да е с друг индекс в модела.
        int modelRow = table.convertRowIndexToModel(selected);
        int id = (Integer) model.getValueAt(modelRow, 0);
        String registration = model.getValueAt(modelRow, 1).toString();
        int answer = JOptionPane.showConfirmDialog(this,
            "Да бъде ли изтрит автомобилът с номер " + registration + "?",
            "Потвърждение за изтриване", JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            int count = deleteData(id);
            JOptionPane.showMessageDialog(this, count == 1
                ? "Автомобилът е изтрит." : "Записът вече не съществува в базата.");
            refreshTable();
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    // Статичните методи могат да се проверяват и без създаване на прозорец.
    static String requiredText(String value, String name, int maximumLength) {
        String text = value.strip();
        if (text.isEmpty() || text.length() > maximumLength) {
            throw new IllegalArgumentException(name + ": въведете от 1 до "
                + maximumLength + " символа.");
        }
        return text;
    }

    static int parseNumber(String value, String name, int minimum, int maximum) {
        try {
            int number = Integer.parseInt(value.strip());
            if (number >= minimum && number <= maximum) {
                return number;
            }
        } catch (NumberFormatException exception) {
            // Същото съобщение важи за букви, дроби и прекалено големи числа.
        }
        throw new IllegalArgumentException(name + ": въведете цяло число от "
            + minimum + " до " + maximum + ".");
    }

    private void showDatabaseError(SQLException exception) {
        String message;
        if (exception.getErrorCode() == 2601 || exception.getErrorCode() == 2627) {
            message = "Вече има автомобил с този регистрационен номер.";
        } else {
            message = "Операцията с базата данни не е изпълнена.\n"
                + "Проверете сървъра, базата fleetdb, таблицата dbo.vehicles,\n"
                + "потребителя, паролата и правата за достъп.\n"
                + "SQLState: " + exception.getSQLState()
                + "; код: " + exception.getErrorCode();
        }
        JOptionPane.showMessageDialog(this, message, "База данни",
            JOptionPane.ERROR_MESSAGE);
    }

    static Properties loadConfiguration(Path path) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        String url = properties.getProperty("url", "").strip();
        String user = properties.getProperty("user", "").strip();
        if (!url.startsWith("jdbc:sqlserver://") || user.isEmpty()) {
            throw new IOException("Попълнете валидни url и user в db.properties.");
        }
        properties.setProperty("url", url);
        properties.setProperty("user", user);
        return properties;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Path path = Path.of(args.length == 0 ? "db.properties" : args[0]);
                Properties properties = loadConfiguration(path);
                // Драйверът се открива автоматично по JDBC. Проверката е без връзка.
                DriverManager.getDriver(properties.getProperty("url"));
                if (properties.getProperty("password", "").isEmpty()) {
                    JPasswordField password = new JPasswordField(22);
                    int answer = JOptionPane.showConfirmDialog(null, password,
                        "Парола за SQL Server", JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE);
                    if (answer != JOptionPane.OK_OPTION) {
                        return;
                    }
                    char[] characters = password.getPassword();
                    properties.setProperty("password", new String(characters));
                    Arrays.fill(characters, '\0');
                    password.setText("");
                }
                FleetApp application = new FleetApp(properties);
                application.setVisible(true);
                application.refreshTable();
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(null,
                    "Не може да се прочете конфигурацията.\n"
                    + "Стартирайте от папка Avtopark и проверете db.properties.\n"
                    + exception.getMessage(), "Настройки", JOptionPane.ERROR_MESSAGE);
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(null,
                    "Microsoft JDBC драйверът липсва. Проверете папка lib\n"
                    + "и стартирайте със start.bat или start.sh.",
                    "JDBC драйвер", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
