# Campus Bank ATM

A JavaFX and JDBC simulator for fictional accounts only.

## Run in Eclipse

1. Install JDK 25, a compatible JavaFX SDK, MySQL 8+, and MySQL Connector/J.
2. In Eclipse, select File > Import > General > Existing Projects into Workspace and select `bank-atm`. In Java Build Path > Libraries, replace any broken local library paths. Add the JavaFX SDK JARs to Modulepath and Connector/J to Classpath.
3. Start MySQL. Open and execute `database/campus_atm_db.sql` in MySQL Workbench using a local account allowed to create the database and tables.
4. Open Run > Run Configurations > Java Application. Select project `ATM` and main class `application.MainApp`. Under Environment, set `ATM_DB_USER` and `ATM_DB_PASSWORD` to your local MySQL credentials. The app expects MySQL at `localhost:3306`; edit `Database.java` if your port differs. Do not commit credentials.
5. Run the app and log in with `00010001` / `1234`. Deposit `50.00`, withdraw `20.00`, then open Transaction History. On a fresh database the balance should be `130.00`.

## Concurrency demo

Run `application.ConcurrencyDemo` with the same database environment variables. It uses `00010002` / `5678` and starts with `100.00`. Of two `70.00` withdrawals, one should succeed, one should fail, and the final balance should be `30.00`. Rerunning the SQL setup does not reset existing balances or history.
