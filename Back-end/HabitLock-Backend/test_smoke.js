/**
 * Quick smoke test for HabitLock Backend v2.0
 * Run with: node test_smoke.js
 */
process.env.JWT_SECRET = process.env.JWT_SECRET || "habitlock_test_secret_key_at_least_32_chars_long";
process.env.DB_PATH = ":memory:";
// Force local devOtp mode during automated smoke test so it never depends on external Gmail SMTP credentials
process.env.GMAIL_USER = "";
process.env.GMAIL_APP_PASSWORD = "";

const app = require("./server");

async function run() {
    const server = await new Promise((resolve) => {
        const s = app.listen(0, "127.0.0.1", () => resolve(s));
    });
    const port = server.address().port;
    const base = `http://127.0.0.1:${port}`;

    async function req(path, options = {}) {
        const res = await fetch(base + path, {
            ...options,
            headers: { "Content-Type": "application/json", ...(options.headers || {}) }
        });
        const data = await res.json().catch(() => ({}));
        return { status: res.status, data };
    }

    try {
        const health = await req("/api/health");
        if (health.status !== 200 || health.data.status !== "OK") throw new Error("Health check failed");

        const reg = await req("/api/auth/register", {
            method: "POST",
            body: JSON.stringify({ fullName: "Nguyen Van A", email: "test@example.com", password: "password123" })
        });
        if (reg.status !== 201 || !reg.data.token) throw new Error("Register failed: " + JSON.stringify(reg));
        const auth = { Authorization: `Bearer ${reg.data.token}` };

        // Forgot password + Reset
        const forgot = await req("/api/auth/forgot-password", {
            method: "POST",
            body: JSON.stringify({ email: "test@example.com" })
        });
        if (forgot.status !== 200 || !forgot.data.devOtp) throw new Error("Forgot password failed: " + JSON.stringify(forgot));

        const reset = await req("/api/auth/reset-password", {
            method: "POST",
            body: JSON.stringify({ email: "test@example.com", otp: forgot.data.devOtp, newPassword: "newpassword123" })
        });
        if (reset.status !== 200) throw new Error("Reset password failed: " + JSON.stringify(reset));

        // Login with new password
        const login = await req("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ email: "test@example.com", password: "newpassword123" })
        });
        if (login.status !== 200 || !login.data.token) throw new Error("Login failed");

        // Create habit
        const created = await req("/api/habits", {
            method: "POST",
            headers: auth,
            body: JSON.stringify({
                name: "Uống nước",
                icon: "💧",
                color: "#2563EB",
                habitType: "health",
                targetValue: 8,
                unit: "ly",
                deadlineTime: "22:00",
                blockApps: true,
                proofType: "qr"
            })
        });
        if (created.status !== 201 || !created.data.habit?.qrSecret) throw new Error("Create habit failed: " + JSON.stringify(created));
        const habitId = created.data.habit.id;
        const qrSecret = created.data.habit.qrSecret;

        // Verify QR Proof
        const qrProof = await req("/api/proof/verify", {
            method: "POST",
            headers: auth,
            body: JSON.stringify({ habitId, method: "qr", qrContent: qrSecret })
        });
        if (qrProof.status !== 200 || !qrProof.data.verified) throw new Error("QR verify failed");

        // Blueprints
        const bps = await req("/api/blueprints");
        if (bps.status !== 200 || bps.data.blueprints.length < 5) throw new Error("Blueprints failed");
        const applyBp = await req(`/api/blueprints/${bps.data.blueprints[0].id}/apply`, {
            method: "POST",
            headers: auth,
            body: JSON.stringify({})
        });
        if (applyBp.status !== 201) throw new Error("Apply blueprint failed");

        // Analytics & Recovery
        const analytics = await req("/api/analytics?range=28d", { headers: auth });
        if (analytics.status !== 200 || analytics.data.achievements.length === 0) throw new Error("Analytics failed");

        const recovery = await req("/api/recovery", { headers: auth });
        if (recovery.status !== 200) throw new Error("Recovery failed");

        console.log("ALL SMOKE TESTS PASSED!");
    } finally {
        server.close();
    }
}

run().catch((err) => {
    console.error("SMOKE TEST FAILED:", err);
    process.exit(1);
});
