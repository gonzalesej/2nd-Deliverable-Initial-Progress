# Café POS System

> Second Deliverable – Initial Progress (50%)

## 📌 Short Description

Café POS is a point-of-sale and management system written in **Java** for a small café. Staff can take and process orders, while admins can manage the menu, user accounts, and settings, review transactions, and view daily sales and system activity logs.

This repository contains the **initial progress (50%)** of the project: the organized source code, screenshots of every panel built so far, and a UML diagram of the system.

## ✨ Main Features (Current Progress)

- **POS** – create orders, add menu items to an order, and track order status
- **Dashboard** – daily sales report and activity overview
- **Transactions** – view past orders
- **Menu Editor** – add, edit, and delete menu items and categories
- **User Accounts** – manage users and their roles (e.g., admin, cashier)
- **System Logs** – record who did what and when (action log)
- **Settings** – basic application settings

## 👥 Team Members and Roles

| Name | Role |
|------|------|
| Kerby Jan Palconete | _(Lead Developer / Project Manager)_ |
| EJ Ella Gonzales | _(UI/UX Designer)_ |
| Nicole Chlouie Untalan | _(Developer)_ |


## 🛠️ Technologies Used

- Java (JDK 17 or newer)
- VS Code with Extension Pack for Java
- Git & GitHub

## 📁 Project Structure

```
2nd-Deliverable-Initial-Progress/
├── src/
│   └── cafe/
│       ├── Main.java      # Program entry point
│       ├── ds/            # Data structure classes
│       ├── model/         # ActionLog, AppSettings, Category, DailySalesReport,
│       │                  # MenuItem, Order, OrderLine, OrderStatus, Role, User
│       ├── service/       # Business logic
│       └── ui/            # User interface panels
├── screenshots/           # Labeled screenshots of each panel
├── uml/                   # UML diagram (image/PDF)
├── .gitignore
└── README.md
```

## ▶️ How to Run the Project

### Requirements

- [JDK 17 or newer](https://adoptium.net/)
- [VS Code](https://code.visualstudio.com/) with the **Extension Pack for Java**
- Git

### Steps (VS Code)

1. **Clone the repository**
   ```bash
   git clone https://github.com/gonzalesej/2nd-Deliverable-Initial-Progress.git
   ```
2. **Open the folder in VS Code** – go to **File → Open Folder** and select `2nd-Deliverable-Initial-Progress`.
3. **Wait for Java to load** – the bottom bar should say **Java: Ready**.
4. **Open `src/cafe/Main.java`**.
5. **Click the ▶ Run button** at the top right of the editor (or press **F5**).

### Steps (Terminal, Windows)

1. Open a terminal in the project folder.
2. Check your Java version (should be 17 or newer):
   ```bash
   java -version
   ```
3. List all source files:
   ```bash
   dir /s /b src\*.java > sources.txt
   ```
4. Compile:
   ```bash
   javac -d out @sources.txt
   ```
5. Run:
   ```bash
   java -cp out cafe.Main
   ```
