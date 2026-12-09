# Phone Agent

One Android app: an accessibility service + an AI brain (Ollama) that runs tasks on the phone.
It only **reads** accessibility settings; it never changes them.

## Deploy from GitHub
1. Create a GitHub repo and push this folder to the `main` branch.
2. Open the repo's **Actions** tab. The "Build APK" workflow runs on every push (or run it manually).
3. When it finishes, download the `phone-agent-apk` artifact and install `app-debug.apk`.

## Use
1. Run Ollama on the phone (Termux): `ollama serve`, and pull a model, e.g. `ollama pull llama3.2`.
2. Open Phone Agent, tap **Open Accessibility settings**, enable **Phone Agent**
   (Android 13+: first allow "restricted settings" in the app's App info menu).
3. Type a task and tap **Start**. **STOP** halts it at any time.

## Safety built in
- Max 25 steps per task, STOP button, log of every action
- Never clicks labels containing: uninstall, factory reset, erase, delete, purchase, buy now, pay, send money
- Password fields are never read
- Screen text is treated as data, not instructions
