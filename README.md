# FoodLoop

FoodLoop is a campus food waste reduction application developed for the WIX1002 Hackathon.

## Technologies Used

### Frontend

- React

- Vite

- JavaScript

- CSS

### Backend

- Pure Java

- Java HttpServer

- Gson for JSON processing

- TXT file storage

The React frontend communicates with the Java backend through HTTP JSON APIs. Business logic, object storage using plain Java arrays and counters, validation, and text file persistence are implemented in Java.

## Project Structure

```text

Food_Loop/

|-- backend/

|   |-- src/

|   |-- data/

|   |-- lib/

|       |-- gson-2.13.2.jar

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

## How to Run the Backend

**Important:** Run the backend from the `backend` directory because the application uses the relative file path `data/users.txt`.

Open PowerShell at the project root:

```powershell

cd backend

```

Compile the Java source files:

```powershell

$files = Get-ChildItem -Recurse -Path src -Filter *.java | ForEach-Object { $_.FullName }

javac -cp "lib/gson-2.13.2.jar" -d out $files

```

Start the backend server:

```powershell

java -cp "out;lib/gson-2.13.2.jar" Main

```

Backend URL:

`http://localhost:8080`

## How to Run the Frontend

Open a separate PowerShell terminal at the project root:

```powershell

cd frontend

npm.cmd ci
npm.cmd run dev

```

Frontend URL:

`http://localhost:5173`

To verify the frontend production build, run `npm.cmd run build` from `frontend/`. The generated `dist/` directory is not committed. The Java compilation command above verifies the backend build.

## Data Storage

The Java backend manages application data using local text files under `backend/data/`, including user accounts (`users.txt`), food listings, reservations, notifications (`notifications.txt`), and waste records (`waste_records.txt`). Records are saved and reloaded by the backend. Local data and generated files are excluded from Git; a fresh clone does not include local demo accounts or records. Register student and cafeteria accounts through the application.

The backend must be started from the `backend` directory to ensure the correct data file is accessed.

## Initial Admin Account

During startup, the application checks whether an Admin account already exists.

- If an Admin account exists, it is loaded without being replaced.

- If no Admin account exists, the application can initialize one using these environment variables:

```powershell

$env:FOODLOOP_ADMIN_NAME = "Admin Name"

$env:FOODLOOP_ADMIN_EMAIL = "admin@example.com"

$env:FOODLOOP_ADMIN_PASSWORD = "Set-A-Strong-Password"

```

Set these variables in the same PowerShell session before starting the backend. Replace the example values with your own administrator details. For a hidden password prompt, use:

```powershell
$env:FOODLOOP_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Admin password" -AsSecureString)).Password
```

Do not commit real passwords or credentials to Git.

## API Base URL

`http://localhost:8080/api`

## Notes

- Keep the backend and frontend running in separate terminals.

- Do not commit generated files, local user data, or passwords to Git.

- Gson is used from `backend/lib/gson-2.13.2.jar`. Gson is used for JSON processing; its use is permitted for this project. The compile and run commands above include the JAR.

## Sustainability and AI

- Students see their own collected meals and savings. Cafeterias see the impact of their listings and their recorded waste. Administrators can view campus-wide totals.
- Cafeterias can record waste and review their history. The Java backend saves records to `backend/data/waste_records.txt` and reloads them on startup.
- Open **Sustainability report** from the cafeteria dashboard to generate and download a text report.

### Configure the AI Advisor

FoodLoop uses Google Gemini 3.1 Flash-Lite (`gemini-3.1-flash-lite`). Create a key in [Google AI Studio](https://aistudio.google.com/api-keys). In the PowerShell terminal that will launch Java, run the following command. Paste your key at the hidden prompt and press Enter.

```powershell
$env:FOODLOOP_AI_API_KEY = [System.Net.NetworkCredential]::new("", (Read-Host "Paste Gemini key" -AsSecureString)).Password
```

Start the Java backend from that same terminal. The key is scoped to that terminal session. Keep it outside the repository.

Sign in as a cafeteria, save a waste record, and open **AI Waste Advisor → Generate recommendations**. Java sends only the record count, total leftover portions, and total recorded waste weight to Gemini. Advice is informational. If Gemini is unavailable, FoodLoop displays an error and the waste and reporting features remain usable.
