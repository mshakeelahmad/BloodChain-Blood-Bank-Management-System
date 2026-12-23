package bloodchain;

/** Describes one table of the BloodChain database and how to show it. */
public final class Entity {
    static final String[] GROUPS = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
    static final String[] GENDERS = {"Male", "Female"};

    public final String title, singular, subtitle, table, idColumn, listSql;
    public final String[] headers;
    public final Field[] fields;
    /** Table column that the drop-down filter works on, or -1. */
    public final int filterColumn;
    public final String[] filterValues;

    private Entity(String title, String singular, String subtitle, String table, String idColumn, String listSql,
                   String[] headers, Field[] fields, int filterColumn, String[] filterValues) {
        this.title = title;
        this.singular = singular;
        this.subtitle = subtitle;
        this.table = table;
        this.idColumn = idColumn;
        this.listSql = listSql;
        this.headers = headers;
        this.fields = fields;
        this.filterColumn = filterColumn;
        this.filterValues = filterValues;
    }

    static final Entity DONOR = new Entity("Donors", "Donor", "People who give blood", "Donor", "donor_id",
            "SELECT donor_id, full_name, gender, age, blood_group, phone, email, city, address, last_donation_date, "
            + "eligibility_status FROM Donor ORDER BY donor_id",
            new String[]{"ID", "Full name", "Gender", "Age", "Blood", "Phone", "Email", "City", "Address", "Last donation", "Status"},
            new Field[]{
                    Field.text("full_name", "Full name", 100).required(),
                    Field.choice("gender", "Gender", GENDERS).required(),
                    Field.integer("age", "Age (18 or above)", 18, 100).required(),
                    Field.choice("blood_group", "Blood group", GROUPS).required(),
                    Field.text("phone", "Phone", 15),
                    Field.text("email", "Email", 100),
                    Field.text("city", "City", 50),
                    Field.text("address", "Address", 150),
                    Field.date("last_donation_date", "Last donation date"),
                    Field.choice("eligibility_status", "Eligibility", "Eligible", "Not Eligible").required()
            }, 4, GROUPS);

    static final Entity RECIPIENT = new Entity("Recipients", "Recipient", "Patients who need blood", "Recipient", "recipient_id",
            "SELECT recipient_id, full_name, gender, age, blood_group_needed, hospital_name, phone, city "
            + "FROM Recipient ORDER BY recipient_id",
            new String[]{"ID", "Full name", "Gender", "Age", "Blood needed", "Hospital", "Phone", "City"},
            new Field[]{
                    Field.text("full_name", "Full name", 100).required(),
                    Field.choice("gender", "Gender", GENDERS).required(),
                    Field.integer("age", "Age", 0, 120),
                    Field.choice("blood_group_needed", "Blood group needed", GROUPS).required(),
                    Field.text("hospital_name", "Hospital", 100),
                    Field.text("phone", "Phone", 15),
                    Field.text("city", "City", 50)
            }, 4, GROUPS);

    static final Entity BANK = new Entity("Blood Banks", "Blood Bank", "Centres that store blood", "BloodBank", "bank_id",
            "SELECT bank_id, bank_name, city, address, contact_no FROM BloodBank ORDER BY bank_id",
            new String[]{"ID", "Bank name", "City", "Address", "Contact"},
            new Field[]{
                    Field.text("bank_name", "Bank name", 100).required(),
                    Field.text("city", "City", 50),
                    Field.text("address", "Address", 150),
                    Field.text("contact_no", "Contact number", 20)
            }, -1, null);

    static final Entity DONATION = new Entity("Donations", "Donation", "Every bag of blood received", "Donation", "donation_id",
            "SELECT n.donation_id, d.full_name, d.blood_group, b.bank_name, n.donation_date, n.quantity_ml "
            + "FROM Donation n JOIN Donor d ON n.donor_id=d.donor_id JOIN BloodBank b ON n.bank_id=b.bank_id ORDER BY n.donation_id",
            new String[]{"ID", "Donor", "Blood", "Blood bank", "Date", "Quantity (ml)"},
            new Field[]{
                    Field.ref("donor_id", "Donor", "SELECT donor_id, CONCAT(full_name,'  (',blood_group,')') FROM Donor ORDER BY full_name"),
                    Field.ref("bank_id", "Blood bank", "SELECT bank_id, bank_name FROM BloodBank ORDER BY bank_name"),
                    Field.date("donation_date", "Donation date").required(),
                    Field.integer("quantity_ml", "Quantity (ml)", 1, 1000).required(),
                    Field.check("apply", "Add 1 unit to this bank's stock")
            }, 2, GROUPS);

    static final Entity INVENTORY = new Entity("Inventory", "Stock Row", "Units available in each bank", "BloodInventory", "inventory_id",
            "SELECT i.inventory_id, b.bank_name, i.blood_group, i.units_available "
            + "FROM BloodInventory i LEFT JOIN BloodBank b ON i.bank_id=b.bank_id ORDER BY i.inventory_id",
            new String[]{"ID", "Blood bank", "Blood", "Units available"},
            new Field[]{
                    Field.ref("bank_id", "Blood bank", "SELECT bank_id, bank_name FROM BloodBank ORDER BY bank_name"),
                    Field.choice("blood_group", "Blood group", GROUPS).required(),
                    Field.integer("units_available", "Units available", 0, 100000).required()
            }, 2, GROUPS);

    static final Entity REQUEST = new Entity("Requests", "Request", "Approve or reject requests for blood", "Request", "request_id",
            "SELECT q.request_id, r.full_name, b.bank_name, q.blood_group, q.units_required, q.request_date, q.status "
            + "FROM Request q LEFT JOIN Recipient r ON q.recipient_id=r.recipient_id "
            + "LEFT JOIN BloodBank b ON q.bank_id=b.bank_id ORDER BY q.request_id",
            new String[]{"ID", "Recipient", "Blood bank", "Blood", "Units", "Date", "Status"},
            new Field[]{
                    Field.ref("recipient_id", "Recipient",
                            "SELECT recipient_id, CONCAT(full_name,'  (needs ',COALESCE(blood_group_needed,'?'),')') FROM Recipient ORDER BY full_name"),
                    Field.ref("bank_id", "Blood bank", "SELECT bank_id, bank_name FROM BloodBank ORDER BY bank_name"),
                    Field.choice("blood_group", "Blood group", GROUPS).required(),
                    Field.integer("units_required", "Units required", 1, 1000).required(),
                    Field.date("request_date", "Request date").required()
            }, 6, new String[]{"Pending", "Approved", "Rejected"});
}
