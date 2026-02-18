import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DataRetriever {

    // Q1 : liste des factures avec total
    public List<InvoiceTotal> findInvoiceTotals() {
        String sql = """
            SELECT i.id, i.customer_name, i.status,
                   SUM(il.quantity * il.unit_price) AS total
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id = i.id
            GROUP BY i.id, i.customer_name, i.status
            ORDER BY i.id
        """;

        List<InvoiceTotal> list = new ArrayList<>();
        DBConnection dbConnection = new DBConnection();

        try (Connection conn = dbConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                InvoiceTotal it = new InvoiceTotal();
                it.id = rs.getInt("id");
                it.customer = rs.getString("customer_name");
                it.status = rs.getString("status");
                it.total = rs.getDouble("total");
                list.add(it);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur findInvoiceTotals", e);
        }

        return list;
    }

    // Q3 : totaux par statut
    public InvoiceStatusTotals computeStatusTotals() {
        String sql = """
            SELECT
                SUM(CASE WHEN status='PAID' THEN quantity*unit_price ELSE 0 END) AS paid,
                SUM(CASE WHEN status='CONFIRMED' THEN quantity*unit_price ELSE 0 END) AS confirmed,
                SUM(CASE WHEN status='DRAFT' THEN quantity*unit_price ELSE 0 END) AS draft
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id=i.id
        """;

        DBConnection dbConnection = new DBConnection();

        try (Connection conn = dbConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            rs.next();
            InvoiceStatusTotals t = new InvoiceStatusTotals();
            t.paid = rs.getDouble("paid");
            t.confirmed = rs.getDouble("confirmed");
            t.draft = rs.getDouble("draft");
            return t;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur computeStatusTotals", e);
        }
    }

    // Q4 : chiffre d'affaires pondéré
    public double computeWeightedTurnover() {
        String sql = """
            SELECT SUM(
                CASE
                    WHEN status='PAID' THEN quantity*unit_price
                    WHEN status='CONFIRMED' THEN quantity*unit_price*0.5
                    ELSE 0
                END
            ) AS total
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id=i.id
        """;

        DBConnection dbConnection = new DBConnection();

        try (Connection conn = dbConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            rs.next();
            return rs.getDouble("total");

        } catch (SQLException e) {
            throw new RuntimeException("Erreur computeWeightedTurnover", e);
        }
    }

    // Q5A : résumé taxes par facture
    public List<InvoiceTaxSummary> findInvoiceTaxSummaries() {
        String sql = """
            SELECT i.id,
                   SUM(quantity*unit_price) AS ht,
                   SUM(quantity*unit_price)*rate/100 AS tva,
                   SUM(quantity*unit_price)*(1+rate/100) AS ttc
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id=i.id
            CROSS JOIN tax_config
            GROUP BY i.id, rate
            ORDER BY i.id
        """;

        List<InvoiceTaxSummary> list = new ArrayList<>();
        DBConnection dbConnection = new DBConnection();

        try (Connection conn = dbConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                InvoiceTaxSummary s = new InvoiceTaxSummary();
                s.id = rs.getInt("id");
                s.ht = rs.getDouble("ht");
                s.tva = rs.getDouble("tva");
                s.ttc = rs.getDouble("ttc");
                list.add(s);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur findInvoiceTaxSummaries", e);
        }

        return list;
    }

    // Q5B : chiffre d'affaires TTC pondéré
    public double computeWeightedTurnoverTtc() {
        String sql = """
            SELECT SUM(
                CASE
                    WHEN status='PAID' THEN quantity*unit_price*(1+rate/100)
                    WHEN status='CONFIRMED' THEN quantity*unit_price*(1+rate/100)*0.5
                    ELSE 0
                END
            ) AS total
            FROM invoice i
            JOIN invoice_line il ON il.invoice_id=i.id
            CROSS JOIN tax_config
        """;

        DBConnection dbConnection = new DBConnection();

        try (Connection conn = dbConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            rs.next();
            return rs.getDouble("total");

        } catch (SQLException e) {
            throw new RuntimeException("Erreur computeWeightedTurnoverTtc", e);
        }
    }
}
