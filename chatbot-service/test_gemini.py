# -*- coding: utf-8 -*-
"""
test_gemini.py
==============
Run this BEFORE starting chatbot.py to verify:
  1. google-genai is the ONLY Google AI SDK installed
  2. Your GEMINI_API_KEY is valid
  3. gemini-2.0-flash responds correctly

Usage:
    set GEMINI_API_KEY=your_key_here
    python test_gemini.py
"""

import os
import sys

# ── 1. Check SDK conflict ──────────────────────────────────────────────────
print("[1] Checking for SDK conflicts...")
try:
    import importlib
    old_sdk = importlib.util.find_spec("google.generativeai")
    if old_sdk:
        print("    CONFLICT: google-generativeai is still installed!")
        print("    Fix: pip uninstall -y google-generativeai google-ai-generativelanguage")
        sys.exit(1)
    else:
        print("    OK - google-generativeai is NOT installed (no conflict)")
except Exception:
    print("    OK - google-generativeai not found")

# ── 2. Import new SDK ──────────────────────────────────────────────────────
print("\n[2] Importing google-genai SDK...")
try:
    from google import genai
    from google.genai import types
    print(f"    OK - google-genai imported successfully")
except ImportError as e:
    print(f"    FAILED: {e}")
    print("    Fix: pip install -U google-genai")
    sys.exit(1)

# ── 3. Check API key ───────────────────────────────────────────────────────
print("\n[3] Checking GEMINI_API_KEY...")
api_key = os.environ.get("GEMINI_API_KEY", "")
if not api_key:
    print("    NOT SET - set it with: set GEMINI_API_KEY=your_key_here")
    sys.exit(1)
print(f"    OK - key found (starts with: {api_key[:8]}...)")

# ── 4. Test API call ───────────────────────────────────────────────────────
print("\n[4] Testing Gemini API call (model: gemini-2.0-flash)...")
try:
    client = genai.Client(api_key=api_key)
    response = client.models.generate_content(
        model="gemini-2.0-flash",
        contents=[
            types.Content(
                role="user",
                parts=[types.Part(text="Reply with exactly: EV chatbot working")]
            )
        ],
        config=types.GenerateContentConfig(
            temperature=0.0,
            max_output_tokens=20,
        )
    )
    reply = response.text.strip()
    print(f"    OK - Gemini responded: {reply}")
except Exception as e:
    print(f"    FAILED: {e}")
    print("\n    Common causes:")
    print("    - Invalid API key (check Google AI Studio)")
    print("    - API key was generated in Cloud Console (wrong project)")
    print("    - Network/proxy issue")
    sys.exit(1)

# ── 5. Summary ─────────────────────────────────────────────────────────────
print("\n" + "=" * 50)
print("  ALL CHECKS PASSED")
print("  You can now start: python chatbot.py")
print("=" * 50)
