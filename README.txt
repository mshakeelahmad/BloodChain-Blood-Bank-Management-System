BloodChain - Java Swing app for your BloodChain MySQL database
==============================================================

WHAT YOU NEED
  1. Java 8 or newer        (check: java -version)
  2. MySQL or MariaDB running (MySQL Server / Workbench, or XAMPP with MySQL started)

RUN IT (Windows)
  1. Unzip the whole folder. Keep "lib" next to BloodChain.jar.
  2. Start MySQL.
  3. Double-click run.bat   (Mac/Linux: sh run.sh)
  4. Enter your MySQL login and press Connect.
       MySQL installer : user root, the password you chose at install
       XAMPP           : user root, password empty (the default)

YOUR DATABASE
  * If BloodChain already exists, the app uses it as it is, with your data.
  * If it does not exist, the app offers to create it from your SQL script.
  * Every Add / Edit / Delete / Approve / Reject is written to MySQL at once.
    To see it in Workbench, run the SELECT again, e.g.  SELECT * FROM Donor;
  * Your table structure is not changed.

SCREENS
  Dashboard, Donors, Recipients, Blood Banks, Donations, Inventory,
  Requests, Reports (the SELECT queries from your script, with the SQL shown)

RULES THE APP APPLIES (good to mention in your viva)
  * New donation: +1 unit in that bank's stock (tick box, on by default) and
    the donor's last donation date is updated. A warning appears if the donor is
    Not Eligible or donated within 90 days.
  * Editing or deleting a donation does NOT change stock; fix it on Inventory.
  * A new request starts as Pending. Approve takes the units out of that bank's
    stock and is refused if there are not enough. Approved/Rejected are final
    (they can be deleted, but not edited).
  * Deleting a donor, recipient or bank also deletes linked records
    (your ON DELETE CASCADE); the app tells you how many first.
  * Approve and donation use transactions: all changes are saved, or none.

SOURCE CODE (src/bloodchain)
  App            starts the program        ConnectDialog  MySQL login
  Db             JDBC connection, queries  Repo           save, delete, approve
  Entity, Field  describe the six tables   FormDialog     add/edit window
  TablePage      list, search, filter      DashboardPage  summary and chart
  ReportsPage    your queries              MainFrame, Theme  layout and design

  To rebuild after editing: build.bat (Windows) or ./build.sh
  In NetBeans / IntelliJ / Eclipse: add the "src" folder as source, add
  lib/mariadb-java-client.jar as a library, run bloodchain.App.

The driver in lib is MariaDB Connector/J (LGPL); it also connects to MySQL.
