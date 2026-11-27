# SnakeLink - LAN Multiplayer Snake (Java Swing + Sockets)

Two players, two computers, one game. One computer hosts, the other joins with the host's IP.

## 1. Run on Mac (for testing)
    cd <this folder>
    bash build-and-test.sh
Test alone: run it twice (two Terminal windows). First window: Host Game. Second window: Join Game, IP = `localhost`.

## 2. Build the Windows installer (.exe)  <-- do this on a WINDOWS PC
1. Install JDK 17 or newer (e.g. Temurin 17, adoptium.net).
2. Install WiX Toolset 3 (needed by jpackage to make .exe) - wixtoolset.org.
3. Open Command Prompt in this folder and run:  build.bat
4. Installer appears in `installer\SnakeLink-1.0.exe`. Double-click it, install, then launch SnakeLink from the Start menu or desktop shortcut.
5. TEST THE INSTALLED APP (not only the code), as the guidelines say.
The installer bundles its own Java runtime, so the lab PC does not need Java installed.
No WiX? Fallback: change `--type exe` to `--type app-image` in build.bat. You get a folder with SnakeLink.exe inside (portable, no installer).

## 3. How to play
Arrow keys or WASD. Eat red food (+10). Hit a wall, yourself, or the other snake and you lose. After 60 seconds the higher score wins. Restart button starts a new round. Your best score is saved in a file.

## 4. Network setup (explain this in the review)
- Both computers on the same Wi-Fi/LAN.
- Computer 1: Host Game. It starts a ServerSocket on port 5000 and shows its IP.
- Computer 2: Join Game, type that IP. It connects with a Socket.
- Allow Java/SnakeLink through the firewall if asked.
- Only one computer? Run two instances: Host in the first, Join with `localhost` in the second.

## 5. Architecture
- Client sends keys (U/D/L/R), NAME, RESTART as text lines.
- Server moves both snakes every 120 ms, checks food/collisions/timer, and sends the full state to both clients.
- Clients only draw the state (server is the single source of truth).

## 6. Files and viva topics
| File | What it does | Topics |
|---|---|---|
| Main.java | Starts the app | static, main, JVM |
| Launcher.java | Start screen, input validation, error messages | Swing, event handling, exceptions |
| GameServer.java | Game logic + networking | threads, synchronized, exceptions, sockets, static final |
| GameClient.java | Game window, drawing, keys | Swing/AWT, event handling, threads, inheritance |
| Snake.java | Snake body and movement | inheritance, interface, collections (LinkedList) |
| Food.java | Food position | inheritance, access modifiers |
| GameObject.java | Abstract parent | abstract class |
| Movable.java | Interface | interface |
| HighScore.java | Saves best score to file | file handling, try-with-resources |
| AppIcon.java | Draws the logo in code | AWT Graphics2D |

Error handling covered: wrong/empty IP, host not running, timeout, port already in use, opponent leaving, connection lost, invalid name, corrupt network message, missing/corrupt high-score file.
Not used (be honest in viva): Servlet/JSP, serialization.

## 7. Build the .exe with GitHub (no Windows PC needed)
1. Create a new GitHub repository named SnakeLink (do not tick "Add a README").
2. Upload all project files (Add file > Upload files). Commit.
3. Add file > Create new file. Name it `.github/workflows/build-windows.yml`, paste the workflow from this repo, commit.
4. Open the Actions tab. "Build Windows Installer" runs by itself (3-6 minutes). When it shows a green tick, open the run and download `SnakeLink-Windows-Installer` under Artifacts. Unzip it to get SnakeLink-1.0.exe.
5. Install and test that .exe on a Windows PC before the review.
