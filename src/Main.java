import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.*;

record SportObject(int id, String name, String region, String address, String date) {}
record RegionCount(String region, int count) {}

class CsvReader {
    private static final Pattern ROW = Pattern.compile("^([0-9]+),(?:\"(.*?)\")?,(?:\"([^\"]*)\")?,(?:\"(.*)\")?,(?:\"([^\"]*)\")?$");
    static String clean(String s) { return s == null || s.isBlank() ? null : s.strip(); }
    static String region(String s) {
        s = clean(s);
        if (s != null && List.of("Москва", "г. Москва", "Московская область").contains(s))
            return "Москва и Московская область";
        return s;
    }
    static List<SportObject> read(Path file) throws Exception {
        var lines = Files.readAllLines(file, Charset.forName("windows-1251"));
        List<SportObject> result = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            Matcher m = ROW.matcher(lines.get(i));
            if (!m.matches()) throw new IllegalArgumentException("Invalid CSV line " + (i + 1));
            result.add(new SportObject(Integer.parseInt(m.group(1)), clean(m.group(2)),
                region(m.group(3)), clean(m.group(4)), clean(m.group(5))));
        }
        return result;
    }
}

class SportDatabase implements AutoCloseable {
    private final Connection connection;
    static final String COUNTS = """
        SELECT r.name, COUNT(o.id) AS total
        FROM regions r JOIN sport_objects o ON o.region_id = r.id
        GROUP BY r.id, r.name
        ORDER BY total DESC, r.name
        """;
    static final String AVERAGE = """
        SELECT AVG(total) FROM (
            SELECT COUNT(o.id) AS total
            FROM regions r JOIN sport_objects o ON o.region_id = r.id
            GROUP BY r.id
        )
        """;
    SportDatabase(Path file) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("CREATE TABLE IF NOT EXISTS regions(id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE)");
            s.execute("CREATE TABLE IF NOT EXISTS sport_objects(id INTEGER PRIMARY KEY, name TEXT, region_id INTEGER REFERENCES regions(id), address TEXT, registration_date TEXT)");
        }
    }
    void importAll(List<SportObject> objects) throws SQLException {
        connection.setAutoCommit(false);
        try (Statement s = connection.createStatement();
             PreparedStatement region = connection.prepareStatement("INSERT OR IGNORE INTO regions(name) VALUES (?)");
             PreparedStatement object = connection.prepareStatement(
                "INSERT INTO sport_objects(id,name,region_id,address,registration_date) VALUES (?,?,(SELECT id FROM regions WHERE name=?),?,?)")) {
            s.executeUpdate("DELETE FROM sport_objects");
            s.executeUpdate("DELETE FROM regions");
            for (SportObject o : objects) {
                if (o.region() != null) {
                    region.setString(1, o.region());
                    region.executeUpdate();
                }
                object.setInt(1, o.id());
                object.setString(2, o.name());
                object.setString(3, o.region());
                object.setString(4, o.address());
                object.setString(5, o.date());
                object.addBatch();
            }
            object.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally { connection.setAutoCommit(true); }
    }
    List<RegionCount> counts(boolean topThree) throws SQLException {
        var result = new ArrayList<RegionCount>();
        try (Statement s = connection.createStatement();
             ResultSet rs = s.executeQuery(COUNTS + (topThree ? " LIMIT 3" : ""))) {
            while (rs.next()) result.add(new RegionCount(rs.getString(1), rs.getInt(2)));
        }
        return result;
    }
    double average() throws SQLException {
        try (Statement s = connection.createStatement(); ResultSet rs = s.executeQuery(AVERAGE)) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }
    public void close() throws SQLException { connection.close(); }
}

class Histogram {
    static BufferedImage draw(List<RegionCount> counts) {
        int step = 32, left = 90, top = 100, bottom = 560;
        int width = left + counts.size() * step + 45, height = 1000;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE); g.fillRect(0,0,width,height);
        g.setColor(new Color(25,40,65)); g.setFont(new Font("SansSerif",Font.BOLD,30));
        g.drawString("Количество объектов спорта по регионам РФ",left,50);
        g.setFont(new Font("SansSerif",Font.PLAIN,17));
        g.drawString("Москва и Московская область объединены; данные из CSV",left,80);
        int max = counts.stream().mapToInt(RegionCount::count).max().orElse(1);
        int ceiling = Math.max(50, ((max + 49)/50)*50);
        int plotWidth = counts.size()*step;
        for(int tick=0; tick<=ceiling; tick+=50) {
            int y=bottom-(bottom-top)*tick/ceiling;
            g.setColor(new Color(225,230,238)); g.drawLine(left,y,left+plotWidth,y);
            g.setColor(new Color(25,40,65)); g.drawString(""+tick,left-55,y+6);
        }
        g.drawLine(left,top,left,bottom); g.drawLine(left,bottom,left+plotWidth,bottom);
        for(int i=0;i<counts.size();i++) {
            RegionCount r=counts.get(i);
            int x=left+i*step+4, h=(bottom-top)*r.count()/ceiling;
            g.setColor(new Color(43,111,179)); g.fillRect(x,bottom-h,step-8,h);
            g.setColor(new Color(25,40,65)); g.setFont(new Font("SansSerif",Font.PLAIN,12));
            g.drawString(""+r.count(),x,bottom-h-5);
            AffineTransform old=g.getTransform();
            g.translate(x+13,bottom+12); g.rotate(Math.PI/2);
            g.setFont(new Font("SansSerif",Font.PLAIN,14)); g.drawString(r.region(),0,0);
            g.setTransform(old);
        }
        g.dispose(); return img;
    }
}

public class Main {
    public static void main(String[] args) throws Exception {
        var objects = CsvReader.read(Path.of("data","sports.csv"));
        try (var db = new SportDatabase(Path.of("sports.db"))) {
            db.importAll(objects);
            var counts = db.counts(false);
            int valid = counts.stream().mapToInt(RegionCount::count).sum();
            System.out.printf("Всего записей: %d%nС регионом: %d%nБез региона: %d%nРегионов: %d%n",
                objects.size(), valid, objects.size()-valid, counts.size());
            System.out.printf(Locale.US,"Среднее количество объектов на регион: %.2f%n",db.average());
            System.out.println("Топ-3 регионов:");
            for (RegionCount r: db.counts(true)) System.out.println(r.region()+": "+r.count());
            Files.createDirectories(Path.of("screenshots"));
            BufferedImage image = Histogram.draw(counts);
            ImageIO.write(image,"png",Path.of("screenshots","histogram.png").toFile());
            if(List.of(args).contains("--show")) SwingUtilities.invokeLater(() -> {
                JFrame frame = new JFrame("Объекты спорта — гистограмма");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.add(new JScrollPane(new JLabel(new ImageIcon(image))));
                frame.setSize(1100,700); frame.setLocationRelativeTo(null); frame.setVisible(true);
            });
        }
    }
}