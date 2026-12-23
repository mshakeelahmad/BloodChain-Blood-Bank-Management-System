package bloodchain;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/** The rules of the blood bank: saving, deleting, donations and request approval. */
public final class Repo {
    private Repo() {}

    public static void save(final Entity e, final Integer id, final Map<String, Object> v) throws Exception {
        Db.transaction(new Db.Work() {
            public void run(Connection c) throws Exception {
                if (e.table.equals("BloodInventory")) checkInventoryUnique(c, id, v);
                if (e.table.equals("Request") && id != null) requirePending(c, id);

                List<String> cols = new ArrayList<String>();
                List<Object> args = new ArrayList<Object>();
                for (Field f : e.fields) {
                    if (f.type == Field.Type.CHECK) continue;
                    cols.add(f.column);
                    args.add(v.get(f.column));
                }
                if (id == null) {
                    if (e.table.equals("Request")) { cols.add("status"); args.add("Pending"); }
                    StringBuilder marks = new StringBuilder();
                    for (int i = 0; i < cols.size(); i++) marks.append(i == 0 ? "?" : ",?");
                    Db.update(c, "INSERT INTO " + e.table + " (" + String.join(",", cols) + ") VALUES (" + marks + ")",
                            args.toArray());
                    if (e.table.equals("Donation") && Boolean.TRUE.equals(v.get("apply"))) applyDonation(c, v);
                } else {
                    args.add(id);
                    Db.update(c, "UPDATE " + e.table + " SET " + String.join("=?,", cols) + "=? WHERE " + e.idColumn + "=?",
                            args.toArray());
                }
            }
        });
    }

    public static void delete(Entity e, int id) throws SQLException {
        Db.update("DELETE FROM " + e.table + " WHERE " + e.idColumn + "=?", id);
    }

    private static void checkInventoryUnique(Connection c, Integer id, Map<String, Object> v) throws Exception {
        Db.Result r = Db.query(c, "SELECT inventory_id FROM BloodInventory WHERE bank_id=? AND blood_group=? AND inventory_id<>?",
                v.get("bank_id"), v.get("blood_group"), id == null ? 0 : id);
        if (!r.rows.isEmpty()) {
            throw new IllegalStateException("This bank already has a stock row for " + v.get("blood_group") + ". Edit that row instead.");
        }
    }

    /** A new donation adds one unit to the bank's stock and updates the donor's last donation date. */
    private static void applyDonation(Connection c, Map<String, Object> v) throws SQLException {
        Object donor = v.get("donor_id"), bank = v.get("bank_id"), date = v.get("donation_date");
        String group = (String) Db.query(c, "SELECT blood_group FROM Donor WHERE donor_id=?", donor).rows.get(0)[0];
        Db.Result stock = Db.query(c, "SELECT inventory_id FROM BloodInventory WHERE bank_id=? AND blood_group=? "
                + "ORDER BY inventory_id LIMIT 1 FOR UPDATE", bank, group);
        if (stock.rows.isEmpty()) {
            Db.update(c, "INSERT INTO BloodInventory (bank_id,blood_group,units_available) VALUES (?,?,1)", bank, group);
        } else {
            Db.update(c, "UPDATE BloodInventory SET units_available=COALESCE(units_available,0)+1 WHERE inventory_id=?",
                    stock.rows.get(0)[0]);
        }
        Db.update(c, "UPDATE Donor SET last_donation_date=? WHERE donor_id=? AND (last_donation_date IS NULL OR last_donation_date<?)",
                date, donor, date);
    }

    private static Object[] requirePending(Connection c, int requestId) throws SQLException {
        Db.Result r = Db.query(c, "SELECT status, bank_id, blood_group, units_required FROM Request WHERE request_id=? FOR UPDATE", requestId);
        if (r.rows.isEmpty()) throw new IllegalStateException("This request no longer exists.");
        Object[] row = r.rows.get(0);
        if (!"Pending".equals(row[0])) {
            throw new IllegalStateException("Only Pending requests can be changed. This one is already " + row[0] + ".");
        }
        return row;
    }

    /** Approves a pending request and takes the units out of that bank's stock. */
    public static void approve(final int requestId) throws Exception {
        Db.transaction(new Db.Work() {
            public void run(Connection c) throws Exception {
                Object[] req = requirePending(c, requestId);
                if (req[1] == null || req[2] == null || req[3] == null) {
                    throw new IllegalStateException("Edit the request first: bank, blood group and units are required.");
                }
                int needed = ((Number) req[3]).intValue();
                if (needed < 1) throw new IllegalStateException("Units required must be at least 1.");
                Db.Result stock = Db.query(c, "SELECT inventory_id, units_available FROM BloodInventory "
                        + "WHERE bank_id=? AND blood_group=? ORDER BY inventory_id FOR UPDATE", req[1], req[2]);
                int total = 0;
                for (Object[] s : stock.rows) total += s[1] == null ? 0 : ((Number) s[1]).intValue();
                if (total < needed) {
                    throw new IllegalStateException("Not enough stock: " + needed + " unit(s) of " + req[2]
                            + " needed, " + total + " available at this bank.");
                }
                for (Object[] s : stock.rows) {
                    int have = s[1] == null ? 0 : ((Number) s[1]).intValue();
                    int take = Math.min(have, needed);
                    if (take > 0) {
                        Db.update(c, "UPDATE BloodInventory SET units_available=units_available-? WHERE inventory_id=?", take, s[0]);
                        needed -= take;
                    }
                }
                Db.update(c, "UPDATE Request SET status='Approved' WHERE request_id=?", requestId);
            }
        });
    }

    public static void reject(final int requestId) throws Exception {
        Db.transaction(new Db.Work() {
            public void run(Connection c) throws Exception {
                requirePending(c, requestId);
                Db.update(c, "UPDATE Request SET status='Rejected' WHERE request_id=?", requestId);
            }
        });
    }
}
