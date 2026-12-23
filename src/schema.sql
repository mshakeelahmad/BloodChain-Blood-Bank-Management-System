CREATE DATABASE BloodChain;
USE BloodChain;

CREATE TABLE Donor(
    donor_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    gender ENUM('Male','Female') NOT NULL,
    age INT CHECK(age>=18),
    blood_group VARCHAR(5) NOT NULL,
    phone VARCHAR(15) UNIQUE,
    email VARCHAR(100) UNIQUE,
    city VARCHAR(50),
    address VARCHAR(150),
    last_donation_date DATE,
    eligibility_status ENUM('Eligible','Not Eligible')
);

INSERT INTO Donor
(full_name,gender,age,blood_group,phone,email,city,address,last_donation_date,eligibility_status)

VALUES
('Ali Khan','Male',22,'A+','03001234567','ali@gmail.com','Lahore','Johar Town','2026-02-10','Eligible'),

('Ahmed Raza','Male',25,'B+','03005556666','ahmed@gmail.com','Lahore','Model Town','2026-03-02','Eligible'),

('Sara Noor','Female',21,'O+','03112223344','sara@gmail.com','Karachi','Gulshan','2026-01-20','Eligible');


CREATE TABLE Recipient(
    recipient_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    gender ENUM('Male','Female'),
    age INT,
    blood_group_needed VARCHAR(5),
    hospital_name VARCHAR(100),
    phone VARCHAR(15),
    city VARCHAR(50)
);

INSERT INTO Recipient
(full_name,gender,age,blood_group_needed,hospital_name,phone,city)

VALUES
('Usman Ali','Male',30,'A+','Jinnah Hospital','03221112222','Lahore'),

('Hina Noor','Female',27,'O+','Services Hospital','03111111111','Lahore');


CREATE TABLE BloodBank(
    bank_id INT AUTO_INCREMENT PRIMARY KEY,
    bank_name VARCHAR(100) NOT NULL,
    city VARCHAR(50),
    address VARCHAR(150),
    contact_no VARCHAR(20)
);

INSERT INTO BloodBank
(bank_name,city,address,contact_no)

VALUES
('City Blood Bank','Lahore','Main Boulevard','042123456'),

('Red Crescent Blood Center','Karachi','Shahrah e Faisal','021987654');


CREATE TABLE Donation(
    donation_id INT AUTO_INCREMENT PRIMARY KEY,
    donor_id INT NOT NULL,
    bank_id INT NOT NULL,
    donation_date DATE,
    quantity_ml INT CHECK(quantity_ml>0),

    FOREIGN KEY(donor_id)
    REFERENCES Donor(donor_id)
    ON DELETE CASCADE,

    FOREIGN KEY(bank_id)
    REFERENCES BloodBank(bank_id)
    ON DELETE CASCADE
);

INSERT INTO Donation
(donor_id,bank_id,donation_date,quantity_ml)

VALUES
(1,1,'2026-04-01',450),
(2,1,'2026-04-10',500),
(3,2,'2026-04-15',450);


CREATE TABLE BloodInventory(
    inventory_id INT AUTO_INCREMENT PRIMARY KEY,
    bank_id INT,
    blood_group VARCHAR(5),
    units_available INT DEFAULT 0,

    FOREIGN KEY(bank_id)
    REFERENCES BloodBank(bank_id)
    ON DELETE CASCADE
);

INSERT INTO BloodInventory
(bank_id,blood_group,units_available)

VALUES
(1,'A+',30),
(1,'B+',25),
(2,'O+',40);


CREATE TABLE Request(
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    recipient_id INT,
    bank_id INT,
    blood_group VARCHAR(5),
    units_required INT,
    request_date DATE,
    status ENUM('Pending','Approved','Rejected'),

    FOREIGN KEY(recipient_id)
    REFERENCES Recipient(recipient_id)
    ON DELETE CASCADE,

    FOREIGN KEY(bank_id)
    REFERENCES BloodBank(bank_id)
    ON DELETE CASCADE
);

INSERT INTO Request
(recipient_id,bank_id,blood_group,units_required,request_date,status)

VALUES
(1,1,'A+',2,'2026-04-20','Approved'),
(2,2,'O+',1,'2026-04-22','Pending');
SELECT * FROM Donor;

SELECT * 
FROM Donor
WHERE eligibility_status='Eligible';

SELECT *
FROM Donor
WHERE blood_group='A+';

SELECT COUNT(*) AS Total_Donations
FROM Donation;

SELECT *
FROM BloodInventory;

SELECT *
FROM BloodInventory
WHERE units_available > 20;

SELECT Donor.full_name, BloodBank.bank_name
FROM Donation
JOIN Donor
ON Donation.donor_id = Donor.donor_id
JOIN BloodBank
ON Donation.bank_id = BloodBank.bank_id;

SELECT *
FROM Request
WHERE status='Pending';

SELECT Recipient.full_name, Request.blood_group
FROM Recipient
JOIN Request
ON Recipient.recipient_id = Request.recipient_id;

SELECT blood_group,
SUM(units_available) AS Total_Units
FROM BloodInventory
GROUP BY blood_group;