CREATE DATABASE collegeDB;
USE DATABASE collegeDB;

CREATE TABLE students (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    course VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE USER IF NOT EXISTS 'username'@'localhost' IDENTIFIED BY 'password';
--CHANGE 'username' and 'password' to what you prefer
GRANT ALL PRIVILEGES ON collegeDB.* TO 'username'@'localhost';
FLUSH PRIVILEGES;

