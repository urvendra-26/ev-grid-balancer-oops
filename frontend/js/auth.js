/* 
 * auth.js - Firebase Authentication Logic
 * Note: Replace the firebaseConfig with your actual Firebase project config.
 */

// Your web app's Firebase configuration
// IMPORTANT: The user must replace these with their own Firebase keys to use actual auth.
const firebaseConfig = {
    apiKey: "YOUR_API_KEY",
    authDomain: "ev-grid-balancer.firebaseapp.com",
    projectId: "ev-grid-balancer",
    storageBucket: "ev-grid-balancer.appspot.com",
    messagingSenderId: "123456789",
    appId: "1:123456789:web:abcdef123456"
};

// Initialize Firebase
try {
    if (!firebase.apps.length) {
        firebase.initializeApp(firebaseConfig);
    }
} catch (e) {
    console.warn("Firebase config not set up. Using mock authentication for demo.", e);
}

// ── MOCK AUTHENTICATION (For Course Demo if Firebase is not configured) ──
const isMockMode = firebaseConfig.apiKey === "YOUR_API_KEY";

const MockAuth = {
    currentUser: null,
    onAuthStateChanged: function(callback) {
        // Check local storage for mock session
        const storedUser = localStorage.getItem("mockUser");
        if (storedUser) {
            this.currentUser = JSON.parse(storedUser);
            callback(this.currentUser);
        } else {
            callback(null);
        }
    },
    signInWithEmailAndPassword: async function(email, password) {
        return new Promise((resolve, reject) => {
            setTimeout(() => {
                if (email && password) {
                    const user = { uid: "U001", email: email, displayName: email.split('@')[0] };
                    this.currentUser = user;
                    localStorage.setItem("mockUser", JSON.stringify(user));
                    resolve({ user });
                } else {
                    reject({ message: "Invalid email or password" });
                }
            }, 500);
        });
    },
    signOut: async function() {
        return new Promise(resolve => {
            this.currentUser = null;
            localStorage.removeItem("mockUser");
            resolve();
        });
    }
};

const auth = isMockMode ? MockAuth : firebase.auth();

// ── UI Logic for Auth Page ──
if (document.body.classList.contains('auth-page')) {
    
    const loginTab = document.getElementById('tab-login');
    const signupTab = document.getElementById('tab-signup');
    const submitBtn = document.getElementById('auth-submit-btn');
    const authForm = document.getElementById('auth-form');
    const errorDiv = document.getElementById('auth-error');
    
    let isLoginMode = true;

    loginTab.addEventListener('click', () => {
        isLoginMode = true;
        loginTab.classList.add('active');
        signupTab.classList.remove('active');
        submitBtn.textContent = 'Log In';
        errorDiv.classList.add('hidden');
    });

    signupTab.addEventListener('click', () => {
        isLoginMode = false;
        signupTab.classList.add('active');
        loginTab.classList.remove('active');
        submitBtn.textContent = 'Sign Up';
        errorDiv.classList.add('hidden');
    });

    authForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const email = document.getElementById('email').value;
        const password = document.getElementById('password').value;
        
        submitBtn.disabled = true;
        submitBtn.textContent = 'Please wait...';
        errorDiv.classList.add('hidden');

        try {
            if (isLoginMode) {
                await auth.signInWithEmailAndPassword(email, password);
            } else {
                if (isMockMode) {
                    await auth.signInWithEmailAndPassword(email, password); // Mock handles both same way
                } else {
                    await auth.createUserWithEmailAndPassword(email, password);
                }
            }
            window.location.href = "index.html"; // Redirect on success
        } catch (error) {
            errorDiv.textContent = error.message;
            errorDiv.classList.remove('hidden');
            submitBtn.disabled = false;
            submitBtn.textContent = isLoginMode ? 'Log In' : 'Sign Up';
        }
    });
    
    // Auto-redirect if already logged in
    auth.onAuthStateChanged(user => {
        if (user) {
            window.location.href = "index.html";
        }
    });

} else {
    // ── Logic for Dashboard Page ──
    auth.onAuthStateChanged(user => {
        if (!user) {
            // Not logged in
            window.location.href = "login.html";
        } else {
            // Logged in
            document.getElementById('user-name').textContent = user.displayName || user.email.split('@')[0];
        }
    });
    
    const logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', () => {
            auth.signOut().then(() => {
                window.location.href = "login.html";
            });
        });
    }
}
