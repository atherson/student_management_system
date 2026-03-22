The Java program is connected to mariadb via JDBC

Ensure youve installed the following applications

1. mariadb -- this is for the database
2. jdbc connector for java -- connecting java to the mariadb database


To run this project locally,
## 1. Clone the repository by:
```bash
git clone https://github.com/atherson/student_management_system
```

## 2. Enter the file directory
Create a file ```config.properties``` and enter the following apart from the content in ' ' :
```bash
db.url='enter your database url without the '' example:' jdbc:mariadb://localhost:3306/collegeDB
db.user='enter_your_database_username'
db.pass='enter_your_database_password'
```

## 3. Open ```setup.sql``` and edit the following:
**username and password** 

## 4. Run this in the same file directory of the project folder:
```bash
sudo mariadb -u root -p < setup.sql
```


