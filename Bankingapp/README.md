# Banking App

Folders

- config/ db.properties holds MySQL address, user and password (not to be shared)
- lib/ put the MySQL Connector/J .jar
- sql/ tables/, reports/, options/ = the queries used by the server; schema/ = scripts to run in Workbench
- src/ BankServer.java
- public/ index.html, styles.css, script.js
- out/ created by javac

Run (from this folder; on Windows use ; instead of :)
javac -cp "lib/_" -d out src/BankServer.java
java -cp "out;lib/_" BankServer - Windows OS
Then open http://localhost:8080
