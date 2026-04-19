@echo off
echo ===========================================================
echo   EV Grid Balancer - AI Chatbot Service
echo   SDK: groq  |  Model: llama3-8b-8192
echo ===========================================================

:: ── Set your Groq API Key ──────────────────────────────────────────────
:: Get a free key at: https://console.groq.com/keys
:: Ensure not to share this key publicly.

IF "%GROQ_API_KEY%"=="" (
    echo.
    echo  [WARN] GROQ_API_KEY is not set.
    echo  Chatbot will run in fallback mode (no AI responses).
    echo.
    echo  To fix, run this before starting:
    echo    set GROQ_API_KEY=your_key_here
    echo.
    echo  Or set it permanently in:
    echo    Windows Settings -^> System -^> Environment Variables
    echo.
    pause
)

set JAVA_API_URL=http://localhost:4567/api

echo.
echo  [STEP 1] Verifying Groq SDK and API key...
python test_gemini.py
IF ERRORLEVEL 1 (
    echo.
    echo  Fix the issues above, then re-run this script.
    pause
    exit /b 1
)

echo.
echo  [STEP 2] Starting chatbot on http://localhost:5001
echo  Press Ctrl+C to stop.
echo.
python chatbot.py

pause
