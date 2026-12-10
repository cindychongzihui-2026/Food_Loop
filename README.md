# FoodLoop

FoodLoop is a campus food waste reduction application developed for the WIX1002 Hackathon. It connects cafeterias with students to redistribute surplus food, reduce food waste, and promote environmental sustainability.

## Technologies Used

### Frontend
- React
- Vite
- JavaScript
- CSS

### Backend
- Java
- Java HttpServer
- Scanner-based Command Line Interface (CLI)
- Gson for GUI HTTP API JSON processing
- HttpURLConnection for AI integration
- Manual JSON processing for AI requests and responses
- TXT file storage

The React GUI communicates with the Java backend through HTTP JSON APIs. The CLI directly accesses the same Java service layer.

All business logic, validation, object storage using plain Java arrays and separate counters, exception handling, and text file persistence are implemented in Java.

## Project Structure

```text
Food_Loop/
|-- backend/
|   |-- src/
|   |   |-- api/
|   |   |-- cli/
|   |   |-- exception/
|   |   |-- model/
|   |   |-- service/
|   |   |-- util/
|   |   |-- Main.java
|   |-- data/
|   |-- lib/
|   |   |-- gson-2.13.2.jar
|   |-- config.example.txt
|-- frontend/
|   |-- src/
|   |-- package.json
|-- README.md
```

## Requirements

- Java JDK 25 (tested with 25.0.4)
- Node.js (tested with 26.13.1)
- npm (tested with 11.20.0)
- Gson library (`backend/lib/gson-2.13.2.jar`)
- Internet connection and Gemini API key for AI features

## Compile the Java Backend

Open PowerShell at the project root:

```powershell
cd backend

$files = Get-ChildItem -Recurse -Path src -Filter *.java | ForEach-Object { $_.FullName }

javac -cp "lib/gson-2.13.2.jar" -d out $files
```

Always run Java from the `backend` directory because the application uses relative paths for data and configuration files.

## Option 1: Run the Graphical User Interface (GUI)

### Start the Java Backend

From the `backend` directory:

```powershell
java -cp "out;lib/gson-2.13.2.jar" Main
```

Backend URL: http://localhost:8080

API base URL: http://localhost:8080/api

### Start the React Frontend

Open a separate PowerShell terminal at the project root:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open http://localhost:5173 in a browser.

To verify the frontend production build:

```powershell
npm.cmd run build
```

## Option 2: Run the Command Line Interface (CLI)

After compiling the Java source files, run the following command from the `backend` directory:

```powershell
java -cp "out;lib/gson-2.13.2.jar" cli.ConsoleMain
```

The CLI provides interactive text menus using Java Scanner.

Users can enter numbered options to navigate between modules. Invalid numerical inputs are handled without terminating the application.

The CLI and GUI reuse the same Java services, models, validation rules, custom exceptions, and persistent data files.

Do not run the CLI and GUI backend simultaneously because separate Java processes may overwrite shared text files.

## Main Features

### Student
- Account registration and authentication
- Profile and account management
- Browse, search, filter, and sort food listings
- Reserve surplus food
- View and cancel reservations
- View reservation history
- View and manage notifications
- View personal sustainability impact

### Cafeteria
- Account registration and authentication
- Profile and account management
- Create, edit, and deactivate food listings
- Manage food reservations and confirm collection
- View and manage notifications
- Record food waste and review waste history
- View sustainability impact and analytics
- Generate and export sustainability reports
- Generate AI-powered food waste reduction recommendations

### Administrator
- Authentication and account management
- View and manage registered users
- Activate and deactivate accounts
- View system-wide sustainability statistics
- Review waste records and analytics
- Generate reports

## Java Programming Concepts

The application demonstrates:

- Variables, operators, and conditional statements
- Loops and methods
- One-dimensional and multidimensional arrays
- Object-oriented programming
- Encapsulation
- Inheritance and method overriding
- Polymorphism
- Interfaces
- Custom exception handling
- File input and output
- Scanner-based interactive menus

Application objects are stored using plain Java arrays with separate counters rather than Java Collections Framework data structures.

## Data Storage

The Java backend saves and reloads application records using local TXT files under `backend/data/`.

| File | Purpose |
|---|---|
| users.txt | Registered user accounts and account information |
| foods.txt | Food listings, prices, quantities, and collection deadlines |
| reservations.txt | Reservation details and reservation status |
| notifications.txt | User notifications and read status |
| waste_records.txt | Cafeteria food waste records |
| ai_log.txt | AI-generated recommendations |

Structured application records use pipe-separated fields. Dates and timestamps use ISO date and date-time formats.

Food prices are stored as integer cents to avoid floating-point errors in monetary calculations.

Local data and generated files are excluded from Git. A fresh clone does not include local demo accounts or records. Register student and cafeteria accounts through the application.

## Initial Admin Account

During startup, the application checks whether an Admin account already exists.

If an Admin account exists, it is loaded without being replaced.

If no Admin account exists, initialize one using the following environment variables:

```powershell
$env:FOODLOOP_ADMIN_NAME = "Admin Name"
$env:FOODLOOP_ADMIN_EMAIL = "admin@example.com"
$env:FOODLOOP_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Admin password" -AsSecureString)).Password
```

Set these variables in the same PowerShell session before starting Java.

Do not commit real passwords or credentials to Git.

## Sustainability and Reporting

Students can view their own collected meals and savings.

Cafeterias can view the impact of their food listings, record food waste, review waste history, and generate sustainability analytics.

Administrators can view campus-wide sustainability statistics.

Sustainability reports include rescued meals, money saved, and recorded food waste.

The CLI supports exporting sustainability reports as TXT files under `backend/reports/`.

The GUI also provides sustainability reporting through the Java backend.

## AI Waste Advisor

FoodLoop integrates Google Gemini 3.1 Flash-Lite (`gemini-3.1-flash-lite`) to provide practical food waste reduction recommendations.

### Configure the API Key

Create a Gemini API key at:

https://aistudio.google.com/api-keys

From the `backend` directory:

```powershell
Copy-Item config.example.txt config.txt
notepad config.txt
```

Replace the placeholder with your actual API key:

```text
AI_API_KEY=YOUR_API_KEY
```

Save the file before starting the application.

The actual `config.txt` file is excluded from Git. Only the example configuration file is included in the repository.

Never commit or share your actual API key.

### Using the AI Advisor

1. Sign in using an active cafeteria account.
2. Add at least one waste record.
3. Open AI Waste Advisor in the GUI or Sustainability menu in the CLI.
4. Generate recommendations.

### AI Implementation

All external AI requests are handled through the Java `AIHelper` class and its `ask(String prompt)` method.

The AI implementation uses:

- `java.net.HttpURLConnection` for HTTP requests
- Manual JSON construction and response parsing using Java string processing
- `config.txt` for API key configuration
- `AIServiceException` for AI-related failures
- TXT logging of generated AI recommendations in `data/ai_log.txt`

Gson is used for the general GUI HTTP APIs, not for external AI request and response processing.

Java sends only aggregate waste information to Gemini, including the number of waste records, total leftover portions, and total recorded waste weight.

If the API key is missing or the AI provider is unavailable, the application displays an error message without terminating the entire system. Other food management, reservation, waste recording, and reporting features remain usable.

AI recommendations are informational.

## Testing

The application has been tested through both the GUI and CLI.

Testing covers authentication, food management, reservations, notifications, sustainability features, TXT report export, AI recommendations, AI logging, and missing API key exception handling.

## Important Notes

- Run Java from the `backend` directory.
- Keep the GUI backend and React frontend in separate terminals.
- Do not run the CLI and GUI backend simultaneously.
- Do not commit API keys, passwords, local user data, or generated files.
- Gson is included for general HTTP API JSON processing.
- AI features require a valid API key and internet connection.

## Live Demo

**Website:** https://foodloop-404notfound-um.onrender.com/

FoodLoop is deployed on Render using Docker and can be accessed without local installation.

### Demo Accounts

| Role | Email | Password |
|---|---|---|
| Student | student.demo@example.com | FoodLoopDemo2026! |
| Cafeteria | cafekk10@example.com | FoodLoopDemo2026! |

Administrator credentials are available upon request.

The AI Waste Advisor is pre-configured for online testing, subject to Gemini API availability.

### Deployment Notes

- Deployment configuration is available in the `feature/deployment` branch.
- The free hosting plan may require 50 seconds or longer to start after inactivity.
- Demo data may reset when the server restarts.
- Local installation remains supported through the instructions above.

